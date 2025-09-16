/* License added by: GRADLE-LICENSE-PLUGIN
 *
 * Copyright (C)2011 - Jeroen van Erp <jeroen@javadude.nl>
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *     http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nl.javadude.gradle.plugins.license

import com.hierynomus.gradle.license.LicenseBasePlugin
import com.hierynomus.gradle.license.tasks.LicenseCheck
import com.hierynomus.gradle.license.tasks.LicenseFormat
import nl.javadude.gradle.plugins.license.header.HeaderDefinitionBuilder
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Before
import org.junit.Test

import static org.hamcrest.CoreMatchers.*
import static org.hamcrest.MatcherAssert.assertThat
import static org.junit.Assert.assertTrue

class LicensePluginTest {
    Project project

    @Before
    void setupProject() {
        project = ProjectBuilder.builder().withProjectDir(new File("testProject")).build()
        def plugin = project.plugins.apply(LicenseBasePlugin)
//        plugin.configureSourceSetRule(JavaBasePlugin.class, "", { ss -> ss.allSource })
    }

    @Test
    void shouldAddLicenseTask() {
        def tasks = project.tasks.withType(License.class).findAll { true }
        assertTrue tasks.isEmpty()
    }

    @Test
    void shouldFindTwoLicenseTaskPerSourceSet() {
        project.apply plugin: 'java'
        def tasks = project.tasks.withType(License.class).findAll { true }
        assertThat tasks.size(), is(4) // [Main,Test].count * 2
    }

    @Test
    void shouldFindMainLicenseTask() {
        project.apply plugin: 'java'
        def task = project.tasks.named("licenseMain").get()
        assertThat task, instanceOf(License.class)
    }

    @Test
    void shouldPointToLicenseFileByDefault() {
        assertThat(project.license.header.name, is("LICENSE"))
    }

    @Test
    void extensionShouldHaveBooleanDocumentedDefaults() {
        assertThat project.license.ignoreFailures, is(false)
        assertThat project.license.dryRun, is(false)
        assertThat project.license.skipExistingHeaders, is(false)
        assertThat project.license.useDefaultMappings, is(true)
        assertThat project.license.strictCheck, is(false)
    }

    @Test
    void extensionShouldNotHaveSourceSets() {
        assertThat project.license.sourceSets, is(notNullValue())
        assertThat project.license.sourceSets.size(), equalTo(0)
    }

    @Test
    void shouldBeAbleToConfigureLicenseToOtherFile() {
        project.license.header = project.file("OTHERLICENSE")
        assertThat(project.license.header.name, is("OTHERLICENSE"))
    }

    @Test
    void shouldConfigureLicenseForTasks() {
        project.apply plugin: 'java'
        def task = project.tasks.named('licenseMain').get()

        assertThat task.header.name, is("LICENSE")
    }

    @Test
    void shouldConfigureManuallyConfiguredTask() {
        project.apply plugin: 'java'
        def task = project.tasks.register('licenseManual', License).get()

        assertThat task.header.name, is("LICENSE")
    }

    @Test
    void manualTaskShouldInheritFromExtension() {
        project.apply plugin: 'java'
        def task = project.tasks.register('licenseManual', License).get()

        assertThat project.license.ignoreFailures, is(false) // Default
        assertThat task.ignoreFailures, is(false)

        project.license.ignoreFailures = true
        assertThat task.isIgnoreFailures(), is(true)
        //assertThat task.getIgnoreFailures(), is(true) // GRADLE-2163, fixed in 1.0-rc1
        assertThat task.ignoreFailures, is(true)
    }

    @Test
    void shouldRunLicenseDuringCheck() {
        project.apply plugin: 'java'
        project.apply plugin: 'com.github.hierynomus.license'
        def task = project.tasks.register('licenseManual', License).get()

        Set<Object> dependsOn = project.tasks.named('check').get().getDependsOn()
        assertThat dependsOn, hasItem(project.tasks.named('license').get())

        // Manual tests don't get registered with check
        assertThat dependsOn, not(hasItem(task))
    }

    @Test
    void shouldRunLicenseFromBaseTasks() {
        project.apply plugin: 'java'
        project.apply plugin: 'com.github.hierynomus.license'
        def task = project.tasks.register('licenseManual', LicenseCheck).get()
        def formatTask = project.tasks.register('licenseManualFormat', LicenseFormat).get()

        Set<Object> dependsOn = project.tasks.named('license').get().getDependsOn()
        assertThat dependsOn, hasItem(project.tasks.named('licenseMain').get())
        assertThat dependsOn, hasItem(project.tasks.named('licenseTest').get())

        // Manual tests don't get registered with check
        assertThat dependsOn, hasItem(task)
        assertThat dependsOn, not(hasItem(formatTask))

        Set<Object> dependsOnFormat = project.tasks.named('licenseFormat').get().getDependsOn()
        assertThat dependsOnFormat, hasItem(project.tasks.named('licenseFormatMain').get())
        assertThat dependsOnFormat, hasItem(project.tasks.named('licenseFormatTest').get())

        // Manual tests don't get registered with format, as the naming is incorrect
        assertThat dependsOnFormat, not(hasItem(task))
        assertThat dependsOnFormat, hasItem(formatTask)
    }

    @Test
    void canAddMappingsAtMultipleLevels() {
        project.apply plugin: 'java'

        def task = project.tasks.named('licenseMain').get()
        project.license.mapping {
            map1 = 'VALUE1'
        }
        task.mapping {
            map2 = 'VALUE2'
        }

        def mappings = task.combinedMappings()
        assert mappings.containsKey('map1')
        assert mappings.containsKey('map2')
    }

    @Test
    void canAddExtraHeaderDefinition() {
        HeaderDefinitionBuilder headerDefinitionBuilder = HeaderDefinitionBuilder.headerDefinition("custom_definition")
        project.license {
            headerDefinition headerDefinitionBuilder
        }

        LicenseExtension extension = project.extensions.getByType(LicenseExtension)

        assertThat(extension.headerDefinitions.isEmpty(), is(false))
        assertThat(extension.headerDefinitions.size(), is(1))
        assertThat(extension.headerDefinitions.named("custom_definition").getOrNull(), is(headerDefinitionBuilder))
    }

    @Test
    void canAddMultipleHeaderDefinitions() {
        project.license {
            headerDefinition HeaderDefinitionBuilder.headerDefinition("some_style")
            headerDefinition HeaderDefinitionBuilder.headerDefinition("some_other_style")
        }

        LicenseExtension extension = project.extensions.getByType(LicenseExtension)

        assertThat(extension.headerDefinitions.isEmpty(), is(false))
        assertThat(extension.headerDefinitions.size(), is(2))
        assertThat(extension.headerDefinitions.named("some_style").get(), is(notNullValue()))
        assertThat(extension.headerDefinitions.named("some_other_style").getOrNull(), is(notNullValue()))
    }
}

