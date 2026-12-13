package neel.nex.modulekit;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;

/** nexModule { ... } block in a module's build.gradle. */
public abstract class NexModuleExtension {
    /** Module root: manifest.json + src/main/java + icon/banner/assets.
     *  Default: the project directory. */
    public abstract DirectoryProperty getModuleDir();
    /** Output .nx file. Default: build/<id-short>-<version>.nx (pack.sh). */
    public abstract RegularFileProperty getOutputFile();
    /** RSA private key (PEM). Unset = pack.sh generates/reuses a dev key
     *  in <moduleDir>/.dev-key/. Releases must keep the same key: the host
     *  pins the author fingerprint on first install. */
    public abstract RegularFileProperty getSigningKey();
    /** nexmodule-api jar to compile against. Unset = kit jar if present,
     *  else host contract sources (see pack.sh). */
    public abstract RegularFileProperty getApiJar();
    /** pack.sh location. Default: ../../plugin/pack.sh from the module
     *  (the kit templates layout); override when vendoring the plugin. */
    public abstract RegularFileProperty getPackScript();
}
