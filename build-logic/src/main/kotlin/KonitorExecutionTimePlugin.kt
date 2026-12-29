import javax.inject.Inject
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.logging.Logging
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.build.event.BuildEventsListenerRegistry
import org.gradle.tooling.events.FinishEvent
import org.gradle.tooling.events.OperationCompletionListener
import org.gradle.tooling.events.task.TaskFinishEvent

/** Logs how long each task took, on CI only. Works with the configuration cache. */
internal abstract class KonitorExecutionTimePlugin @Inject constructor(
    private val events: BuildEventsListenerRegistry
) : Plugin<Project> {
    override fun apply(project: Project) {
        if (!Env.CI) return
        val timings = project.gradle.sharedServices.registerIfAbsent("konitorTaskTimings", TaskTimings::class.java) {}
        events.onTaskCompletion(timings)
    }
}

internal abstract class TaskTimings : BuildService<BuildServiceParameters.None>, OperationCompletionListener {
    private val logger = Logging.getLogger(TaskTimings::class.java)

    override fun onFinish(event: FinishEvent) {
        if (event !is TaskFinishEvent) return
        logger.lifecycle("${event.descriptor.taskPath} took ${event.result.endTime - event.result.startTime} ms")
    }
}
