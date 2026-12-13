package neel.nex.modulekit;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/** Gradle plugin id: neel.nex.module
 *
 *  plugins { id 'neel.nex.module' }
 *  nexModule {
 *      // moduleDir  = layout.projectDirectory          (default)
 *      // outputFile = layout.buildDirectory.file('hello-1.0.0.nx')
 *      // signingKey = file('keys/release-private.pem') // unset = dev key
 *      // apiJar     = file('../../nexmodule-api/build/libs/nexmodule-api.jar')
 *      // packScript = file('../../plugin/pack.sh')     (default, kit layout)
 *  }
 *  // then: ./gradlew packNx   (or: gradle packNx)
 */
public class NexModulePlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        NexModuleExtension ext = project.getExtensions()
                .create("nexModule", NexModuleExtension.class);
        ext.getModuleDir().convention(project.getLayout().getProjectDirectory());
        ext.getPackScript().convention(project.getLayout().getProjectDirectory()
                .file("../../plugin/pack.sh"));
        project.getTasks().register("packNx", PackNxTask.class, task -> {
            task.setGroup("nexplayer");
            task.setDescription("Compile, dex, sign and zip this module as a .nx");
            task.getModuleDir().convention(ext.getModuleDir());
            task.getPackScript().convention(ext.getPackScript());
            task.getSigningKey().convention(ext.getSigningKey());
            task.getApiJar().convention(ext.getApiJar());
            task.getOutputFile().convention(ext.getOutputFile());
        });
    }
}
