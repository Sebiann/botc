import command.clearDisplays
import command.updateNightSight
import config.Bulbs
import config.Config
import config.bulbKey
import event.PlayerEvents
import game.Game
import io.papermc.paper.command.brigadier.CommandSourceStack
import java.io.File
import org.bukkit.block.Block
import org.bukkit.plugin.java.JavaPlugin
import org.incendo.cloud.annotations.AnnotationParser
import org.incendo.cloud.execution.ExecutionCoordinator
import org.incendo.cloud.paper.PaperCommandManager
import org.spongepowered.configurate.kotlin.extensions.get
import org.spongepowered.configurate.kotlin.objectMapperFactory
import org.spongepowered.configurate.yaml.YamlConfigurationLoader

class Botc : JavaPlugin() {
    lateinit var config: Config
        private set
    lateinit var bulbs: Bulbs
        private set
    var game: Game? = null
        set(value) { field?.clearDisplays(); field = value } // a replaced or stopped game shouldn't leave roles on screen

    override fun onEnable() {
        reloadConfig()
        registerCommands()
        registerEvents()
        server.scheduler.runTaskTimer(this, Runnable { game?.updateNightSight() }, 0, 10) // twice a second
    }

    private fun registerCommands() {
        val commandManager = PaperCommandManager.builder()
            .executionCoordinator(ExecutionCoordinator.simpleCoordinator())
            .buildOnEnable(this)

        AnnotationParser(commandManager, CommandSourceStack::class.java).parseContainers()
    }

    private fun registerEvents() {
        server.pluginManager.registerEvents(PlayerEvents(), this)
    }

    private fun yaml(name: String) = YamlConfigurationLoader.builder()
        .file(File(dataFolder, name))
        .defaultOptions { options ->
            options.serializers { builder ->
                builder.registerAnnotatedObjects(objectMapperFactory())
            }
        }
        .build()

    // Kept apart from config.yml: saving rewrites the whole file and would drop config.yml's comments.
    private val bulbsLoader by lazy { yaml("bulbs.yml") }

    /** Loads config.yml, copying the default on first run, and bulbs.yml. **/
    override fun reloadConfig() {
        if (!File(dataFolder, "config.yml").exists()) saveResource("config.yml", false)
        config = yaml("config.yml").load().get(Config::class)!!
        bulbs = bulbsLoader.load().get(Bulbs::class) ?: Bulbs()
        logger.info("Loaded configuration.")
    }

    /** Saves [block] as the bulb in front of [seat] (1 = first seat) and writes bulbs.yml. */
    fun setBulb(seat: Int, block: Block) {
        bulbs = Bulbs(bulbs.seats + (seat to block.bulbKey))
        bulbsLoader.save(bulbsLoader.createNode().set(Bulbs::class.java, bulbs))
    }
}

val plugin: Botc get() = JavaPlugin.getPlugin(Botc::class.java)
val logger get() = plugin.logger
