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

import java.util.Collection;
import java.util.Collections;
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

/**
 * IDMapper implementation for UniChem, the EBI compound identifier mapping service.
 *
 * <p>This is template code: the webservice calls are not implemented yet.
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

	private final IDMapperCapabilities capabilities;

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

	/** {@inheritDoc} */
	public Set<Xref> mapID(Xref src,
			DataSource... tgtDataSources) throws IDMapperException
	{
		// TODO: POST {baseUrl}/compounds with the source and compound identifier,
		//   and convert the returned sources into Xrefs, filtered by tgtDataSources
		return Collections.emptySet();
	}

	/** {@inheritDoc} */
	public boolean xrefExists(Xref xref) throws IDMapperException {
		// TODO: check whether UniChem knows this compound
		return false;
	}

}
