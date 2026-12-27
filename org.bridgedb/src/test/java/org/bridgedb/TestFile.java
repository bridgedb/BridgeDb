/*
 *BridgeDb,
 *An abstraction layer for identifier mapping services, both local and online.
 *Copyright (c) 2006-2009 BridgeDb Developers
 *
 *Licensed under the Apache License, Version 2.0 (the "License");
 *you may not use this file except in compliance with the License.
 *You may obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 *Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS,
 *WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *See the License for the specific language governing permissions and limitations under the License.
 */
package org.bridgedb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bridgedb.file.IDMapperFile;
import org.bridgedb.file.IDMapperText;
import org.bridgedb.file.IDMappingReader;
import org.bridgedb.file.IDMappingReaderFromDelimitedReader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Test identifier mapping using a tab-delimited text file.
 */
public class TestFile {
	
	private static URL YEAST_IDS;
	private static DataSource ENSEMBL;
    private static DataSource ENTREZ;
    private static DataSource EMBL;
    private static Xref XREF1;

    @BeforeAll
    public static void init() {
    	YEAST_IDS = TestFile.class.getClassLoader().getResource("yeast_id_mapping.txt");
        ENSEMBL = DataSource.mock("En", "Ensembl").asDataSource();
        ENTREZ = DataSource.mock("L", "Entrez Gene").asDataSource();
        EMBL = DataSource.mock("Em", "EMBL").asDataSource();
        XREF1 = new Xref("YHR055C", ENSEMBL);
    }

	@Test
	public void testFiles()
	{
		assertNotNull(YEAST_IDS);
	}
	
	@Test
	public void testRead() throws IDMapperException, IOException
	{
		IDMapperFile idMapper = new IDMapperText(YEAST_IDS);

        Set<Xref> srcXrefs = new HashSet<Xref>();
        srcXrefs.add(XREF1);

        DataSource[] tgtDataSources = new DataSource[] { ENSEMBL, ENTREZ, EMBL };

		long start = System.currentTimeMillis();
        // mapID for the first time will trigger reading
		Map<Xref, Set<Xref>> mapXrefs = idMapper.mapID(srcXrefs, tgtDataSources);
		long end = System.currentTimeMillis();
		long delta = end - start;
		System.out.println (delta);
		//measure.add ("timing::text file non-transitive", "" + delta, "msec");

		Set<Xref> expected = new HashSet<Xref>();
        expected.addAll (Arrays.asList(
        		new Xref("YHR055C", ENSEMBL),
        		new Xref("U00061", EMBL),
        		new Xref("K02204", EMBL),
        		new Xref("AY558517", EMBL),
        		new Xref("AY693077", EMBL),
        		new Xref("856452", ENTREZ),
        		new Xref("856450", ENTREZ)
        		));
        Set<Xref> xrefs = mapXrefs.get(XREF1);
        assertEquals (expected, xrefs);

        for (Xref xr : xrefs) {
            System.out.println(xr.getDataSource().getFullName() + ": " + xr.getId());
        }
        
        Xref nonsense = new Xref ("Humbug", DataSource.register("EbSc", "Ebenizer Scrooge").asDataSource());
        // non-existent id should just return empty list.
        assertEquals (0, idMapper.mapID(nonsense).size());

	}

	@Test
	public void testBlankIds() throws IDMapperException
	{
		IDMapperFile idMapper = new IDMapperText(YEAST_IDS);

		// Q0010 has an empty cell in the Entrez Gene column
		Xref q0010 = new Xref("Q0010", ENSEMBL);
		assertTrue (idMapper.xrefExists(q0010));
		assertEquals (0, idMapper.mapID(q0010, ENTREZ).size());
		assertFalse (idMapper.xrefExists(new Xref("", ENTREZ)));
	}

	@Test
	public void testBlankIdsDoNotLinkRows() throws IDMapperException
	{
		String text = "Ensembl\tEntrez Gene\tEMBL\n" +
				"G1\t\tE1\n" +
				"G2\t \tE2,,E3\n" +
				"G3\t3\tE3\n";
		for (String idDelimiter : new String[] { null, "," })
		{
			IDMappingReader reader = new IDMappingReaderFromDelimitedReader(
					new StringReader(text), "\t", idDelimiter, true);
			reader.getDataSources();
			Map<Xref, Set<Xref>> mappings = reader.getIDMappings();
			assertEquals (new HashSet<Xref>(Arrays.asList(
					new Xref("G1", ENSEMBL), new Xref("E1", EMBL))),
					mappings.get(new Xref("G1", ENSEMBL)));
			for (Xref ref : mappings.keySet())
			{
				assertFalse (ref.getId().trim().isEmpty());
			}
		}
	}

	@Disabled
	@Test
	public void testTransitive() throws MalformedURLException, IDMapperException
	{
		IDMapperFile idMapper = new IDMapperText(YEAST_IDS,
				new char[] { '\t' },
				new char[] { ',' },
				true);

        Set<Xref> srcXrefs = new HashSet<Xref>();
        srcXrefs.add(XREF1);

        DataSource[] tgtDataSources = new DataSource[] { ENSEMBL, ENTREZ, EMBL };

		long start = System.currentTimeMillis();
        // mapID for the first time will trigger reading
		Map<Xref, Set<Xref>> mapXrefs = idMapper.mapID(srcXrefs, tgtDataSources);
		long end = System.currentTimeMillis();
		long delta = end - start;
		System.out.println (delta);
		System.out.println (mapXrefs);
        Set<Xref> xrefs = mapXrefs.get(XREF1);

        for (Xref xr : xrefs) {
            System.out.println(xr.getDataSource().getFullName() + ": " + xr.getId());
        }
	}
	
}
