package hu.blackbelt.judo.platform.standalone;

/*-
 * #%L
 * JUDO Platform Standalone
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class FileStoreDirectoryTest {

    @TempDir
    Path directory;

    @Test
    void aMissingDirectoryIsCreated() {
        StandaloneApplication.checkFileStoreDirectory(directory.resolve("new/files").toString());
        assertTrue(Files.isDirectory(directory.resolve("new/files")));
    }

    @Test
    void aDirectoryOfAnotherUserStopsTheStart() throws Exception {
        final Path files = Files.createDirectory(directory.resolve("files"));
        Files.setPosixFilePermissions(files, PosixFilePermissions.fromString("r-xr-xr-x"));
        assumeFalse(Files.isWritable(files), "root can write everything");
        assertStops(files);
        assertStops(files.resolve("new"));
    }

    @Test
    void oneDirectoryOfAnotherUserInsideStopsTheStart() throws Exception {
        final Path files = Files.createDirectories(directory.resolve("ab/cd")).getParent();
        StandaloneApplication.checkFileStoreDirectory(directory.toString());
        Files.setPosixFilePermissions(files, PosixFilePermissions.fromString("r-xr-xr-x"));
        assumeFalse(Files.isWritable(files), "root can write everything");
        assertStops(directory, files);
    }

    @Test
    void aFileWithThisNameStopsTheStart() throws Exception {
        assertStops(Files.createFile(directory.resolve("files")));
    }

    private static void assertStops(final Path files) {
        assertStops(files, files);
    }

    private static void assertStops(final Path files, final Path reported) {
        final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> StandaloneApplication.checkFileStoreDirectory(files.toString()));
        assertEquals("JUDO_PLATFORM_FILESTORE_DIRECTORY: the user of this process cannot write the directory " + reported, e.getMessage());
    }
}
