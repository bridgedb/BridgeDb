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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bridgedb.DataSource;
import org.bridgedb.IDMapperException;
import org.bridgedb.bio.DataSourceTxt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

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
