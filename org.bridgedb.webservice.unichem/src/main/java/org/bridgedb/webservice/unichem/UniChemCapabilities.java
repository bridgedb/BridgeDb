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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bridgedb.DataSource;
import org.bridgedb.IDMapperCapabilities;
import org.bridgedb.IDMapperException;

/**
 * Capabilities of the UniChem IDMapper.
 *
 * <p>This is template code: the webservice calls are not implemented yet.
 */
final class UniChemCapabilities implements IDMapperCapabilities {

	private final String baseUrl;
	private Map<String, String> properties = new HashMap<String, String>();

	/**
	 * Capabilities for the UniChem IDMapper.
	 * @param baseUrl base Url, e.g. https://www.ebi.ac.uk/unichem/api/v1
	 * @throws IDMapperException when the webservice was not available.
	 */
	UniChemCapabilities(String baseUrl) throws IDMapperException {
		this.baseUrl = baseUrl;
		// TODO: load the UniChem sources (GET /sources) and map them to DataSources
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
		// TODO: return the DataSources that correspond to UniChem sources
		return new HashSet<DataSource>();
	}

	/** {@inheritDoc} */
	public Set<DataSource> getSupportedTgtDataSources()
		throws IDMapperException
	{
		// TODO: return the DataSources that correspond to UniChem sources
		return new HashSet<DataSource>();
	}

	/** {@inheritDoc} */
	public boolean isFreeSearchSupported() {
		return false;
	}

	/** {@inheritDoc} */
	public boolean isMappingSupported(DataSource src, DataSource tgt)
	throws IDMapperException {
		// TODO: true when both src and tgt are UniChem sources
		return false;
	}
}
