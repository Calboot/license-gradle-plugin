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
import com.mycila.maven.plugin.license.document.DocumentPropertiesLoader;
import com.mycila.maven.plugin.license.header.HeaderDefinition;

import java.io.File;
import java.nio.charset.Charset;
import java.util.Map;

import static org.codehaus.plexus.util.FileUtils.extension;

/**
 * <b>Date:</b> 14-Feb-2008<br>
 * <b>Author:</b> Mathieu Carbou (mathieu.carbou@gmail.com)
 */
public final class DocumentFactory {

    public static String getRelativeFile(File baseDirectory, Document document) {
        String prefix = baseDirectory.getAbsolutePath();
        String whole  = document.getFile().getAbsolutePath();
        if (whole.startsWith(prefix)) {
            return whole.substring(prefix.length() + 1);
        } else {
            return document.getFile().getPath();
        }
    }

    private final Map<String, String> mapping;

    private final Map<String, HeaderDefinition> definitions;

    private final File baseDirectory;

    private final Charset encoding;

    private final String[] keywords;

    private final DocumentPropertiesLoader documentPropertiesLoader;

    public DocumentFactory(File baseDirectory, Map<String, String> mapping, Map<String, HeaderDefinition> definitions, Charset encoding, String[] keywords, DocumentPropertiesLoader documentPropertiesLoader) {
        this.mapping = mapping;
        this.definitions = definitions;
        this.baseDirectory = baseDirectory;
        this.encoding = encoding;
        this.keywords = keywords.clone();
        this.documentPropertiesLoader = documentPropertiesLoader;
    }

    private Document getWrapper(String file, Charset encoding) {
        return getWrapper(new File(baseDirectory, file), encoding);
    }

    private Document getWrapper(File file, Charset encoding) {
        String headerType = mapping.get(extension(file.getName()).toLowerCase());
        if (headerType == null) {
            headerType = mapping.get("");
        } else {
            headerType = headerType.toLowerCase();
        }
        return new Document(file, definitions.get(headerType), encoding, keywords, documentPropertiesLoader);
    }

    public Document createDocuments(String file) {
        return getWrapper(file, encoding);
    }

    public Document createDocuments(File file) {
        return getWrapper(file, encoding);
    }

}
