// Copyright 2026 Egon Willighagen <egonw@users.sf.net>
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
// http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
//
package org.bridgedb.webservice.unichem;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bridgedb.BridgeDb;
import org.bridgedb.DataSource;
import org.bridgedb.IDMapper;
import org.bridgedb.IDMapperCapabilities;
import org.bridgedb.IDMapperException;
import org.bridgedb.Xref;
import org.bridgedb.impl.InternalUtils;
import org.bridgedb.webservice.IDMapperWebservice;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * IDMapper implementation for UniChem, the EBI compound identifier mapping service.
 */
public class UniChem extends IDMapperWebservice
{
	/** Default location of the UniChem REST API. */
	public static final String DEFAULT_BASE_URL = "https://www.ebi.ac.uk/unichem/api/v1";

	static {
		BridgeDb.register ("idmapper-unichem", new Driver());
	}

	private final static class Driver implements org.bridgedb.Driver {
		/** private constructor to prevent outside instantiation. */
		private Driver() { }

		/** {@inheritDoc} */
		public IDMapper connect(String location) throws IDMapperException  {
			if (location == null || location.isEmpty()) location = DEFAULT_BASE_URL;
			return new UniChem(location);
		}
	}

	private final String baseUrl;

	private final UniChemCapabilities capabilities;

	/**
	 * @param baseUrl base Url, e.g. https://www.ebi.ac.uk/unichem/api/v1
	 * @throws IDMapperException when service is unavailable
	 */
	UniChem (String baseUrl) throws IDMapperException
	{
		this.baseUrl = baseUrl;

		//Get the capabilities
		capabilities = new UniChemCapabilities(baseUrl);
	}

	private boolean isConnected = true;

	/** {@inheritDoc} */
	public void close() throws IDMapperException { isConnected = false; }

	/** {@inheritDoc} */
	public Set<Xref> freeSearch(String text, int limit)
	throws IDMapperException
	{
		throw new UnsupportedOperationException("Free search is not supported by UniChem");
	}

	/** {@inheritDoc} */
	public IDMapperCapabilities getCapabilities() {
		return capabilities;
	}

	/** {@inheritDoc} */
	public boolean isConnected() {
		return isConnected;
	}

	/** {@inheritDoc} */
	public Map<Xref, Set<Xref>> mapID(Collection<Xref> srcXrefs,
			DataSource... tgtDataSources) throws IDMapperException
	{
		return InternalUtils.mapMultiFromSingle(this, srcXrefs, tgtDataSources);
	}

	/**
	 * Maps the identifier with the UniChem compounds call. The result includes
	 * the source identifier itself, as UniChem returns it too.
	 * {@inheritDoc}
	 */
	public Set<Xref> mapID(Xref src,
			DataSource... tgtDataSources) throws IDMapperException
	{
		Set<DataSource> dsFilter = new HashSet<DataSource>();
		if (tgtDataSources != null) dsFilter.addAll(Arrays.asList(tgtDataSources));

		JsonObject json = findCompounds(src);
		if (json == null) return Collections.emptySet();

		Set<Xref> result = new HashSet<Xref>();
		for (JsonElement compound : json.getAsJsonArray("compounds")) {
			for (JsonElement element : compound.getAsJsonObject().getAsJsonArray("sources")) {
				JsonObject source = element.getAsJsonObject();
				DataSource ds = capabilities.getDataSource(source.get("id").getAsInt());
				if (ds == null) continue; // a UniChem source without BridgeDb DataSource
				if (dsFilter.size() == 0 || dsFilter.contains(ds)) {
					result.add(new Xref(source.get("compoundId").getAsString(), ds));
				}
			}
		}
		return result;
	}

	/** {@inheritDoc} */
	public boolean xrefExists(Xref xref) throws IDMapperException {
		JsonObject json = findCompounds(xref);
		return json != null && json.getAsJsonArray("compounds").size() > 0;
	}

	/**
	 * Looks up a compound with the UniChem compounds call.
	 * @param xref the identifier to look up
	 * @return the JSON response, or null when the DataSource is not in UniChem or the
	 *     compound was not found
	 * @throws IDMapperException when the webservice could not be used
	 */
	private JsonObject findCompounds(Xref xref) throws IDMapperException {
		if (xref == null || xref.getId() == null || xref.getDataSource() == null) return null;
		Integer sourceID = capabilities.getSourceID(xref.getDataSource());
		if (sourceID == null) return null;

		JsonObject query = new JsonObject();
		query.addProperty("compound", xref.getId());
		query.addProperty("sourceID", sourceID);
		query.addProperty("type", "sourceID");

		HttpURLConnection con = null;
		try {
			con = (HttpURLConnection) URI.create(baseUrl + "/compounds").toURL().openConnection();
			con.setRequestMethod("POST");
			con.setRequestProperty("accept", "application/json");
			con.setRequestProperty("Content-Type", "application/json");
			con.setDoOutput(true);
			try (OutputStream out = con.getOutputStream()) {
				out.write(query.toString().getBytes(StandardCharsets.UTF_8));
			}
			int response = con.getResponseCode();
			if (response != HttpURLConnection.HTTP_OK)
				throw new IDMapperException("HTTP response from UniChem for " + xref + ": "
					+ response + " - " + con.getResponseMessage());
			try (Reader reader = new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8)) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				String status = json.get("response").getAsString();
				if ("Not found".equals(status)) return null;
				if (!"Success".equals(status))
					throw new IDMapperException("UniChem could not look up " + xref + ": " + status);
				return json;
			}
		} catch (IOException | JsonParseException | IllegalStateException | NullPointerException e) {
			throw new IDMapperException("Could not look up " + xref + " in UniChem", e);
		} finally {
			if (con != null) con.disconnect();
		}
	}

}
