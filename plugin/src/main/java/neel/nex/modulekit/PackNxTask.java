package neel.nex.modulekit;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** packNx: compile against the module API, d8-dex, sign
 *  (SHA256withRSA over manifest+dex+icon+banner+sorted assets) and zip
 *  the .nx. The work itself lives in pack.sh so the exact same route
 *  runs with no Gradle and no network; this task is the Gradle front
 *  door (inputs/outputs, up-to-date checks) over that one route. */
public abstract class PackNxTask extends DefaultTask {
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getModuleDir();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getPackScript();

    @Optional @InputFile @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getSigningKey();

    @Optional @InputFile @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getApiJar();

    @Optional @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /** Signing-key identity affects the output but the key bytes must
     *  never be snapshotted into Gradle state; track only its path. */
    @Input @Optional
    public String getSigningKeyPath() {
        return getSigningKey().isPresent()
                ? getSigningKey().get().getAsFile().getAbsolutePath() : null;
    }

    @TaskAction
    public void pack() throws Exception {
        File script = getPackScript().get().getAsFile();
        if (!script.isFile())
            throw new GradleException("pack.sh not found: " + script
                    + " (set nexModule.packScript)");
        List<String> cmd = new ArrayList<>();
        cmd.add("bash");
        cmd.add(script.getAbsolutePath());
        cmd.add(getModuleDir().get().getAsFile().getAbsolutePath());
        if (getOutputFile().isPresent()) {
            cmd.add("--out");
            cmd.add(getOutputFile().get().getAsFile().getAbsolutePath());
        }
        if (getSigningKey().isPresent()) {
            cmd.add("--key");
            cmd.add(getSigningKey().get().getAsFile().getAbsolutePath());
        }
        if (getApiJar().isPresent()) {
            cmd.add("--api");
            cmd.add(getApiJar().get().getAsFile().getAbsolutePath());
        }
        getLogger().lifecycle("packNx: {}", String.join(" ", cmd));
        Process p = new ProcessBuilder(cmd).inheritIO().start();
        int code = p.waitFor();
        if (code != 0) throw new GradleException("pack.sh failed (exit " + code + ")");
    }
}
