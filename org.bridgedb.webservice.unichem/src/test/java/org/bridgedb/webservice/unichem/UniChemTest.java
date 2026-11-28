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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.Set;

import org.bridgedb.DataSource;
import org.bridgedb.IDMapperException;
import org.bridgedb.Xref;
import org.bridgedb.bio.DataSourceTxt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("webservice")
public class UniChemTest {

	private static UniChem service;

	@BeforeAll
    public static void init() throws IDMapperException {
		if (DataSource.getDataSources().size() == 0) DataSourceTxt.init();
		UniChemTest.service = new UniChem(UniChem.DEFAULT_BASE_URL);
		assertNotNull(service);
		assertTrue(service.isConnected());
	}

	@Test
	public void testMapBenzene() throws IDMapperException {
		assertNotNull(service);
		assertTrue(service.isConnected());
		// benzene in HMDB
		Xref hmdb = new Xref("HMDB0001505", DataSource.getExistingBySystemCode("Ch"));
		Set<Xref> mappings = service.mapID(hmdb);
		// benzene in the RCSB PDB (Chemical Component Dictionary)
		boolean foundPDB = false;
		for (Xref mapping : mappings) {
			if ("BNZ".equals(mapping.getId())) foundPDB = true;
		}
		assertTrue(foundPDB, "Expected the PDB ligand BNZ in the mappings, but got: " + mappings);
	}

	@Test
	public void testMapBenzeneToPDBLigand() throws IDMapperException {
		DataSource pdbLigand = DataSource.getExistingBySystemCode("Pdl");
		Xref hmdb = new Xref("HMDB0001505", DataSource.getExistingBySystemCode("Ch"));
		Set<Xref> mappings = service.mapID(hmdb, pdbLigand);
		// rcsb_pdb and pdbe both return BNZ, which should end up as one Xref
		assertEquals(Collections.singleton(new Xref("BNZ", pdbLigand)), mappings);
	}

	@Test
	public void testMapFromPDBLigand() throws IDMapperException {
		DataSource hmdbDS = DataSource.getExistingBySystemCode("Ch");
		Xref bnz = new Xref("BNZ", DataSource.getExistingBySystemCode("Pdl"));
		Set<Xref> mappings = service.mapID(bnz, hmdbDS);
		assertTrue(mappings.contains(new Xref("HMDB0001505", hmdbDS)), "Got: " + mappings);
	}

	@Test
	public void testMapUnknownCompound() throws IDMapperException {
		Xref unknown = new Xref("HMDB9999999", DataSource.getExistingBySystemCode("Ch"));
		assertTrue(service.mapID(unknown).isEmpty());
	}

	@Test
	public void testMapUnsupportedDataSource() throws IDMapperException {
		// Ensembl is not a UniChem source
		Xref ensembl = new Xref("ENSG00000139618", DataSource.getExistingBySystemCode("En"));
		assertTrue(service.mapID(ensembl).isEmpty());
	}

	@Test
	public void testXrefExists() throws IDMapperException {
		assertTrue(service.xrefExists(new Xref("HMDB0001505", DataSource.getExistingBySystemCode("Ch"))));
		assertFalse(service.xrefExists(new Xref("HMDB9999999", DataSource.getExistingBySystemCode("Ch"))));
	}
}
