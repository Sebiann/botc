import command.clearDisplays
import command.updateDisplays
import config.Config
import game.Game
import io.papermc.paper.command.brigadier.CommandSourceStack
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.java.JavaPlugin
import org.incendo.cloud.annotations.AnnotationParser
import org.incendo.cloud.execution.ExecutionCoordinator
import org.incendo.cloud.paper.PaperCommandManager
import org.spongepowered.configurate.kotlin.extensions.get
import org.spongepowered.configurate.kotlin.objectMapperFactory
import org.spongepowered.configurate.yaml.YamlConfigurationLoader
import java.io.File

class Botc : JavaPlugin() {
    private lateinit var commandManager: PaperCommandManager<CommandSourceStack>
    lateinit var config: Config
        private set
    var game: Game? = null
        set(value) { field?.clearDisplays(); field = value } // a replaced or stopped game shouldn't leave roles on screen

    override fun onEnable() {
        logger.info("Botc is starting up.")
        reloadConfig()
        registerCommands()
        // Scoreboards reset on rejoin, so give returning players their sidebar back.
        server.pluginManager.registerEvents(object : Listener {
            @EventHandler
            fun onJoin(e: PlayerJoinEvent) { game?.updateDisplays() }

            // Dying in Minecraft clears potion effects, so dead players would lose their ghost look.
            @EventHandler
            fun onRespawn(e: PlayerPostRespawnEvent) { game?.updateDisplays() }
        }, this)
    }

    override fun onDisable() {
        logger.info("Botc is shutting down.")
    }

    private fun registerCommands() {
        commandManager = PaperCommandManager.builder()
            .executionCoordinator(ExecutionCoordinator.simpleCoordinator())
            .buildOnEnable(this)

        AnnotationParser(commandManager, CommandSourceStack::class.java).parseContainers()
    }

    /** Loads config.yml, copying the default on first run. **/
    override fun reloadConfig() {
        val configFile = File(dataFolder, "config.yml")
        if (!configFile.exists()) saveResource("config.yml", false)

        val loader = YamlConfigurationLoader.builder()
            .file(configFile)
            .defaultOptions { options ->
                options.serializers { builder ->
                    builder.registerAnnotatedObjects(objectMapperFactory())
                }
            }
            .build()

        config = loader.load().get(Config::class)!!
        logger.info("Loaded configuration.")
    }
}

val plugin: Botc get() = JavaPlugin.getPlugin(Botc::class.java)
val logger get() = plugin.logger
