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

import com.android.build.gradle.AppPlugin
import com.android.build.gradle.LibraryPlugin
import com.hierynomus.gradle.license.LicenseBasePlugin
import com.hierynomus.gradle.license.tasks.LicenseCheck
import com.hierynomus.gradle.license.tasks.LicenseFormat
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

import static org.hamcrest.CoreMatchers.*
import static org.hamcrest.MatcherAssert.assertThat
import static org.junit.Assert.assertFalse

@RunWith(Parameterized.class)
class AndroidLicensePluginTest {
    Project project
    String pluginName
    Class pluginClass

    @Parameterized.Parameters(name = "Plugin {0}")
    static Collection<Object[]> pluginTypes() {
        Object[][] params = [
                ['com.android.application', AppPlugin],
                ['com.android.library', LibraryPlugin]
        ];
        return Arrays.asList(params);
    }

    AndroidLicensePluginTest(pluginName, pluginClass) {
        this.pluginName = pluginName
        this.pluginClass = pluginClass
    }

    @Before
    void setupProject() {
        project = ProjectBuilder.builder().withProjectDir(new File("testProject")).build()
        project.plugins.apply(LicenseBasePlugin)
        project.apply plugin: pluginName

        // Otherwise we'd need a project.evaluate() which would trigger Android SDK detection
//        plugin.configureSourceSetRule(pluginClass, "Android", { ss -> ss.java.sourceFiles + ss.res.sourceFiles })
    }

    @Test
    void shouldAddLicenseTask() {
        def tasks = project.tasks.withType(License.class).findAll { true }
        print(tasks)
        assertFalse tasks.isEmpty()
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
    void shouldFindTwoLicenseTaskPerSourceSet() {
        def tasks = project.tasks.withType(License.class).findAll { true }
        assertThat tasks.size(), is(24) // [androidTest, debug, main, release, test, testDebug, testRelease].count * 2
    }

    @Test
    void shouldFindMainLicenseTask() {
        def task = project.tasks.named("licenseAndroidMain").get()
        assertThat task, instanceOf(License.class)
    }

    @Test
    void shouldFindDebugLicenseTask() {
        def task = project.tasks.named("licenseAndroidDebug").get()
        assertThat task, instanceOf(License.class)
    }

    @Test
    void shouldFindReleaseLicenseTask() {
        def task = project.tasks.named("licenseAndroidRelease").get()
        assertThat task, instanceOf(License.class)
    }

    @Test
    void shouldFindTestLicenseTask() {
        def task = project.tasks.named("licenseAndroidAndroidTest").get()
        assertThat task, instanceOf(License.class)
    }

    @Test
    void extensionShouldHaveSourceSetsWithJava() {
        assertThat project.license.sourceSets.size(), equalTo(project.sourceSets.size())
    }

    @Test
    void shouldConfigureLicenseForTasks() {
        def task = project.tasks.named('licenseAndroidMain').get()

        assertThat task.header.name, is("LICENSE")
    }

    @Test
    void shouldConfigureManuallyConfiguredTask() {
        def task = project.tasks.register('licenseManual', LicenseCheck).get()

        assertThat task.header.name, is("LICENSE")
    }

    @Test
    void manualTaskShouldInheritFromExtension() {
        def task = project.tasks.register('licenseManual', LicenseCheck).get()

        assertThat project.license.ignoreFailures, is(false) // Default
        assertThat task.ignoreFailures, is(false)

        project.license.ignoreFailures = true
        assertThat task.isIgnoreFailures(), is(true)
        //assertThat task.getIgnoreFailures(), is(true) // GRADLE-2163, fixed in 1.0-rc1
        assertThat task.ignoreFailures, is(true)
    }

    @Test
    void shouldRunLicenseDuringCheck() {
        project.apply plugin: 'com.github.hierynomus.license'
        def task = project.tasks.register('licenseManual', LicenseCheck).get()

        Set<Object> dependsOn = project.tasks.named('check').get().getDependsOn()
        assertThat dependsOn, hasItem(project.tasks.named('license').get())

        // Manual tests don't get registered with check
        assertThat dependsOn, not(hasItem(task))
    }

    @Test
    void shouldRunLicenseFromBaseTasks() {
        project.apply plugin: "com.github.hierynomus.license"
        def manual = project.tasks.register('licenseManualCheck', LicenseCheck).get()

        def manualFormat = project.tasks.register('licenseManualFormat', LicenseFormat).get()

        Set<Object> dependsOn = project.tasks.named('license').get().getDependsOn()
        assertThat dependsOn, hasItem(project.tasks.named('licenseAndroidMain').get())
        assertThat dependsOn, hasItem(project.tasks.named('licenseAndroidAndroidTest').get())

        // Manual tests also get registered with check.
        assertThat dependsOn, hasItem(manual)
        assertThat dependsOn, not(hasItem(manualFormat))

        Set<Object> dependsOnFormat = project.tasks.named('licenseFormat').get().getDependsOn()
        assertThat dependsOnFormat, hasItem(project.tasks.named('licenseFormatAndroidMain').get())
        assertThat dependsOnFormat, hasItem(project.tasks.named('licenseFormatAndroidAndroidTest').get())

        // Manual test does not get registered with format, as it does not have the correct name.
        assertThat dependsOnFormat, not(hasItem(manual))
        assertThat dependsOnFormat, hasItem(manualFormat)
    }

    @Test
    void canAddMappingsAtMultipleLevels() {
        def task = project.tasks.named('licenseAndroidMain').get()
        project.license.mapping {
            it.map1 = 'VALUE1'
        }
        task.mapping {
            it.map2 = 'VALUE2'
        }

        def mappings = task.combinedMappings()
        assert mappings.containsKey('map1')
        assert mappings.containsKey('map2')
    }
}
