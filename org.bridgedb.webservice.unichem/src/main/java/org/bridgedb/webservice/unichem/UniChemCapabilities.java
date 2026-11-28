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
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bridgedb.DataSource;
import org.bridgedb.IDMapperCapabilities;
import org.bridgedb.IDMapperException;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Capabilities of the UniChem IDMapper.
 *
 * <p>The list of UniChem sources is downloaded only once per JVM, the first time
 * an instance is created, and shared by all later instances.
 */
final class UniChemCapabilities implements IDMapperCapabilities {

	/** A single source, as listed by the UniChem /sources/ call. */
	static final class Source {
		final int id;
		final String name;
		final String label;
		final String baseIdUrl;

		Source(int id, String name, String label, String baseIdUrl) {
			this.id = id;
			this.name = name;
			this.label = label;
			this.baseIdUrl = baseIdUrl;
		}
	}

	/**
	 * UniChem source names (the "name" field) with a matching BridgeDb system code.
	 * Sources not listed here are not available as DataSource. Both rcsb_pdb and
	 * pdbe use the PDB Chemical Component Dictionary codes, so they share one DataSource.
	 */
	private static final Map<String, String> SYSTEM_CODES = new HashMap<String, String>();
	static {
		SYSTEM_CODES.put("bindingdb", "Bnd");
		SYSTEM_CODES.put("brenda", "Brl");
		SYSTEM_CODES.put("CCDC", "Csd");
		SYSTEM_CODES.put("chebi", "Ce");
		SYSTEM_CODES.put("chembl", "Cl");
		SYSTEM_CODES.put("clinicaltrials", "Ct");
		SYSTEM_CODES.put("comptox", "Ect");
		SYSTEM_CODES.put("drugbank", "Dr");
		SYSTEM_CODES.put("drugcentral", "Dc");
		SYSTEM_CODES.put("fdasrs", "Un");
		SYSTEM_CODES.put("foodb", "Fdb");
		SYSTEM_CODES.put("hmdb", "Ch");
		SYSTEM_CODES.put("lipidmaps", "Lm");
		SYSTEM_CODES.put("nmrshiftdb2", "Nmr");
		SYSTEM_CODES.put("pdbe", "Pdl");
		SYSTEM_CODES.put("probes_and_drugs", "Pad");
		SYSTEM_CODES.put("pubchem", "Cpc");
		SYSTEM_CODES.put("rcsb_pdb", "Pdl");
		SYSTEM_CODES.put("surechembl", "Scl");
		SYSTEM_CODES.put("swisslipids", "Sl");
		SYSTEM_CODES.put("wikipedia", "Wi");
	}

	/** UniChem sources by source ID, loaded once per JVM. */
	private static Map<Integer, Source> sources = null;

	private Map<String, String> properties = new HashMap<String, String>();
	private final Set<DataSource> dataSources;
	private final Map<Integer, DataSource> dataSourceBySourceID = new HashMap<Integer, DataSource>();
	private final Map<DataSource, Integer> sourceIDByDataSource = new HashMap<DataSource, Integer>();

	/**
	 * Capabilities for the UniChem IDMapper.
	 * @param baseUrl base Url, e.g. https://www.ebi.ac.uk/unichem/api/v1
	 * @throws IDMapperException when the webservice was not available.
	 */
	UniChemCapabilities(String baseUrl) throws IDMapperException {
		for (Source source : getSources(baseUrl).values()) {
			DataSource ds = toDataSource(source);
			if (ds == null) continue;
			dataSourceBySourceID.put(source.id, ds);
			// when several UniChem sources share a DataSource, query the one with the lowest ID
			Integer current = sourceIDByDataSource.get(ds);
			if (current == null || source.id < current) sourceIDByDataSource.put(ds, source.id);
		}
		this.dataSources = Collections.unmodifiableSet(new HashSet<DataSource>(dataSourceBySourceID.values()));
	}

	/**
	 * @param sourceID UniChem source ID
	 * @return the matching DataSource, or null when BridgeDb has none
	 */
	DataSource getDataSource(int sourceID) {
		return dataSourceBySourceID.get(sourceID);
	}

	/**
	 * @param dataSource a BridgeDb DataSource
	 * @return the UniChem source ID to query for this DataSource, or null when UniChem has none
	 */
	Integer getSourceID(DataSource dataSource) {
		return sourceIDByDataSource.get(dataSource);
	}

	/**
	 * Returns the UniChem sources, downloading them on the first call in this JVM.
	 * @param baseUrl base Url, only used on the first call
	 * @return unmodifiable map of sources, by UniChem source ID
	 * @throws IDMapperException when the webservice was not available.
	 */
	static synchronized Map<Integer, Source> getSources(String baseUrl) throws IDMapperException {
		if (sources == null) sources = Collections.unmodifiableMap(loadSources(baseUrl));
		return sources;
	}

	/**
	 * @param source a UniChem source
	 * @return true when a BridgeDb system code is defined for this source
	 */
	static boolean hasSystemCode(Source source) {
		return SYSTEM_CODES.containsKey(source.name);
	}

	/**
	 * @param source a UniChem source
	 * @return the matching DataSource, or null when BridgeDb has none
	 */
	static DataSource toDataSource(Source source) {
		String sysCode = SYSTEM_CODES.get(source.name);
		if (sysCode == null || !DataSource.systemCodeExists(sysCode)) return null;
		return DataSource.getExistingBySystemCode(sysCode);
	}

	private static Map<Integer, Source> loadSources(String baseUrl) throws IDMapperException {
		HttpURLConnection con = null;
		try {
			con = (HttpURLConnection) URI.create(baseUrl + "/sources/").toURL().openConnection();
			con.setRequestProperty("accept", "application/json");
			int response = con.getResponseCode();
			if (response != HttpURLConnection.HTTP_OK)
				throw new IDMapperException("HTTP response from UniChem: " + response + " - " + con.getResponseMessage());
			try (Reader reader = new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8)) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				if (!"Success".equals(json.get("response").getAsString()))
					throw new IDMapperException("UniChem did not return the sources: " + json.get("response"));
				Map<Integer, Source> results = new HashMap<Integer, Source>();
				for (JsonElement element : json.getAsJsonArray("sources")) {
					JsonObject src = element.getAsJsonObject();
					Source source = new Source(
						src.get("sourceID").getAsInt(),
						src.get("name").getAsString(),
						src.get("nameLabel").getAsString(),
						src.get("baseIdUrl").isJsonNull() ? null : src.get("baseIdUrl").getAsString()
					);
					results.put(source.id, source);
				}
				return results;
			}
		} catch (IOException | JsonParseException | IllegalStateException | NullPointerException e) {
			throw new IDMapperException("Could not load the UniChem sources from " + baseUrl, e);
		} finally {
			if (con != null) con.disconnect();
		}
	}

	/** {@inheritDoc} */
	public Set<String> getKeys() {
		return properties.keySet();
	}

	/** {@inheritDoc} */
	public String getProperty(String key) {
		return properties.get(key);
	}

	/** {@inheritDoc} */
	public Set<DataSource> getSupportedSrcDataSources()
		throws IDMapperException
	{
		return dataSources;
	}

	/** {@inheritDoc} */
	public Set<DataSource> getSupportedTgtDataSources()
		throws IDMapperException
	{
		return dataSources;
	}

	/** {@inheritDoc} */
	public boolean isFreeSearchSupported() {
		return false;
	}

	/** {@inheritDoc} */
	public boolean isMappingSupported(DataSource src, DataSource tgt)
	throws IDMapperException {
		return dataSources.contains(src) && dataSources.contains(tgt);
	}
}
