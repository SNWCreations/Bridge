package bridge.gradle;

import bridge.compiler.BridgeCompiler;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileSystemOperations;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.IgnoreEmptyDirectories;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.SkipWhenEmpty;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;
import org.gradle.workers.WorkAction;
import org.gradle.workers.WorkParameters;
import org.gradle.workers.WorkerExecutor;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;

@DisableCachingByDefault(because = "The transformation is inexpensive relative to storing its output")
public abstract class CompileBridges extends DefaultTask {
    @InputFiles
    @SkipWhenEmpty
    @IgnoreEmptyDirectories
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getCompiledClasses();

    @OutputDirectory
    public abstract DirectoryProperty getTransformedClasses();

    @Classpath
    public abstract ConfigurableFileCollection getHierarchyClasspath();

    @Input
    public abstract ListProperty<String> getIncludes();

    @Input
    public abstract ListProperty<String> getExcludes();

    @Input
    public abstract ListProperty<String> getFlags();

    @Inject
    protected abstract FileSystemOperations getFileSystem();

    @Inject
    protected abstract WorkerExecutor getWorkers();

    @TaskAction
    public void compile() {
        getFileSystem().sync(spec -> {
            spec.from(getCompiledClasses());
            spec.into(getTransformedClasses());
        });
        getWorkers().processIsolation().submit(Transform.class, parameters -> {
            parameters.getClasses().set(getTransformedClasses());
            parameters.getHierarchyClasspath().from(getHierarchyClasspath());
            parameters.getIncludes().set(getIncludes());
            parameters.getExcludes().set(getExcludes());
            parameters.getFlags().set(getFlags());
        });
    }

    public interface Parameters extends WorkParameters {
        DirectoryProperty getClasses();
        ConfigurableFileCollection getHierarchyClasspath();
        ListProperty<String> getIncludes();
        ListProperty<String> getExcludes();
        ListProperty<String> getFlags();
    }

    public abstract static class Transform implements WorkAction<Parameters> {
        @Override
        public void execute() {
            Parameters parameters = getParameters();
            try {
                BridgeCompiler.compile(
                        parameters.getClasses().get().getAsFile().toPath(),
                        parameters.getHierarchyClasspath().getFiles().stream().map(File::toPath).toList(),
                        parameters.getIncludes().get(), parameters.getExcludes().get(), parameters.getFlags().get());
            } catch (IOException exception) {
                throw new UncheckedIOException("Could not transform classes with Bridge", exception);
            }
        }
    }
}
