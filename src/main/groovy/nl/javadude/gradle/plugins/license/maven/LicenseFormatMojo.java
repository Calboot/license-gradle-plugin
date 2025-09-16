/**
 * Copyright (C)2011 - Jeroen van Erp <jeroen@javadude.nl>
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package nl.javadude.gradle.plugins.license.maven;

import com.mycila.maven.plugin.license.document.Document;
import com.mycila.maven.plugin.license.header.Header;
import org.gradle.api.logging.Logger;
import org.gradle.api.logging.Logging;

import java.io.File;
import java.util.Collection;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Reformat files with a missing header to add it
 *
 * @author Mathieu Carbou (mathieu.carbou@gmail.com)
 */
public final class LicenseFormatMojo implements CallbackWithFailure {

    public final Collection<File> missingHeaders = new ConcurrentLinkedQueue<File>();

    Logger logger = Logging.getLogger(LicenseCheckMojo.class);

    File baseDirectory;

    /**
     * Whether to create new files which have changes or to make them inline
     */
    protected boolean dryRun = false;

    /**
     * Whether to skip file where a header has been detected
     */
    protected boolean skipExistingHeaders = false;

    public LicenseFormatMojo(File baseDirectory, boolean dryRun, boolean skipExistingHeaders) {
        this.baseDirectory = baseDirectory;
        this.dryRun = dryRun;
        this.skipExistingHeaders = skipExistingHeaders;
    }

    public void onHeaderNotFound(Document document, Header header) {
        document.parseHeader();
        if (document.headerDetected()) {
            if (skipExistingHeaders) {
                logger.info("Keeping license header in: {}", DocumentFactory.getRelativeFile(baseDirectory, document));
                return;
            } else {
                document.removeHeader();
            }
        }
        logger.lifecycle("Updating license header in: {}", DocumentFactory.getRelativeFile(baseDirectory, document));
        document.updateHeader(header);
        missingHeaders.add(document.getFile());
        if (!dryRun) {
            document.save();
        } else {
            String name = document.getFile().getName() + ".licensed";
            File   copy = new File(document.getFile().getParentFile(), name);
            logger.debug("Result saved to: {}", copy);
            document.saveTo(copy);
        }
    }

    public void onExistingHeader(Document document, Header header) {
        logger.info("Header OK in: {}", DocumentFactory.getRelativeFile(baseDirectory, document));
    }

    @Override
    public void onUnknownFile(Document document, Header header) {
        logger.error("Unknown file: {}", DocumentFactory.getRelativeFile(baseDirectory, document));
    }

    @Override
    public boolean hadFailure() {
        // Can't really fail, since we're actually modifying files
        return false;
    }

    @Override
    public Collection<File> getAffected() {
        return missingHeaders;
    }

}
