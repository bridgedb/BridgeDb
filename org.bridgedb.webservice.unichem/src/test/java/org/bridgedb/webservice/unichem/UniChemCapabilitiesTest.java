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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.bridgedb.DataSource;
import org.bridgedb.IDMapperException;
import org.bridgedb.bio.DataSourceTxt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("webservice")
public class UniChemCapabilitiesTest {

	private static UniChemCapabilities capabilities;
	private static DataSource hmdb;

	@BeforeAll
	public static void init() throws IDMapperException {
		if (DataSource.getDataSources().size() == 0) DataSourceTxt.init();
		hmdb = DataSource.getExistingBySystemCode("Ch");
		capabilities = new UniChemCapabilities(UniChem.DEFAULT_BASE_URL);
		assertNotNull(capabilities);
	}

	@Test
	public void testSourcesLoadedOnce() throws IDMapperException {
		Map<Integer, UniChemCapabilities.Source> sources = UniChemCapabilities.getSources(UniChem.DEFAULT_BASE_URL);
		assertNotNull(sources);
		assertSame(sources, UniChemCapabilities.getSources(UniChem.DEFAULT_BASE_URL));
		assertSame(sources, UniChemCapabilities.getSources("http://localhost:1"), "Sources must not be downloaded again");
		new UniChemCapabilities(UniChem.DEFAULT_BASE_URL);
		assertSame(sources, UniChemCapabilities.getSources(UniChem.DEFAULT_BASE_URL));
	}

	@Test
	public void testSources() throws IDMapperException {
		Map<Integer, UniChemCapabilities.Source> sources = UniChemCapabilities.getSources(UniChem.DEFAULT_BASE_URL);
		assertEquals("hmdb", sources.get(18).name);
		assertEquals("rcsb_pdb", sources.get(3).name);
	}

	@Test
	public void testHMDBToPDBLigandSupported() throws IDMapperException {
		assertTrue(capabilities.isMappingSupported(hmdb, DataSource.getExistingBySystemCode("Pdl")));
	}

	@Test
	public void testHMDBToPDBStructureNotSupported() throws IDMapperException {
		// UniChem has ligands, like BNZ, not PDB structures
		assertFalse(capabilities.isMappingSupported(hmdb, DataSource.getExistingBySystemCode("Pd")));
	}

	@Test
	public void testAllMappedSourcesKnown() throws IDMapperException {
		// every UniChem source with a mapping must resolve to an existing DataSource
		for (UniChemCapabilities.Source source : UniChemCapabilities.getSources(UniChem.DEFAULT_BASE_URL).values()) {
			if (UniChemCapabilities.hasSystemCode(source))
				assertNotNull(UniChemCapabilities.toDataSource(source), "No DataSource for UniChem source " + source.name);
		}
	}

	@Test
	public void testFreeSearchNotSupported() {
		assertFalse(capabilities.isFreeSearchSupported());
	}

	@Test
	public void testHMDBIsSource() throws IDMapperException {
		assertTrue(capabilities.getSupportedSrcDataSources().contains(hmdb),
			"Expected HMDB as supported source, but got: " + capabilities.getSupportedSrcDataSources());
	}

	@Test
	public void testHMDBIsTarget() throws IDMapperException {
		assertTrue(capabilities.getSupportedTgtDataSources().contains(hmdb),
			"Expected HMDB as supported target, but got: " + capabilities.getSupportedTgtDataSources());
	}
}
