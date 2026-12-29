package bridge.gradle;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;

import java.util.List;

public final class BridgePlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getPlugins().withType(JavaPlugin.class, java -> configureJava(project));
    }

    private static void configureJava(Project project) {
        SourceSet main = project.getExtensions().getByType(JavaPluginExtension.class)
                .getSourceSets().getByName(SourceSet.MAIN_SOURCE_SET_NAME);
        TaskProvider<JavaCompile> compileJava = project.getTasks().named(main.getCompileJavaTaskName(), JavaCompile.class);
        TaskProvider<CompileBridges> bridges = project.getTasks().register("compileBridges", CompileBridges.class, task -> {
            task.setGroup("build");
            task.setDescription("Transforms compiled Java classes with Bridge.");
            task.getCompiledClasses().set(compileJava.flatMap(JavaCompile::getDestinationDirectory));
            task.getTransformedClasses().set(project.getLayout().getBuildDirectory().dir("classes/bridge/main"));
            task.getHierarchyClasspath().from(
                    project.getConfigurations().named(main.getCompileClasspathConfigurationName()),
                    project.getConfigurations().named(main.getRuntimeClasspathConfigurationName()));
            task.getIncludes().convention(List.of("**/*.class"));
            task.getExcludes().convention(List.of());
            task.getFlags().convention(List.of());
        });

        ConfigurableFileCollection classes = (ConfigurableFileCollection) main.getOutput().getClassesDirs();
        classes.setFrom(bridges.flatMap(CompileBridges::getTransformedClasses));
        project.getTasks().named(main.getClassesTaskName()).configure(task -> task.dependsOn(bridges));
    }
}
