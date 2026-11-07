package com.personaltrade.backend

import com.personaltrade.backend.broker.BrokerFactory
import com.personaltrade.backend.broker.BrokerGateway
import com.personaltrade.backend.broker.PaperTradingBroker
import com.personaltrade.backend.db.DatabaseFactory
import com.personaltrade.backend.intelligence.StrategyEngines
import com.personaltrade.backend.plugins.*
import io.ktor.server.application.*
import io.ktor.server.netty.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.ktor.ext.inject
import org.slf4j.LoggerFactory

fun main(args: Array<String>): Unit = EngineMain.main(args)

fun Application.module() {
    val logger = LoggerFactory.getLogger("Application")
    logger.info("Bootstrapping Personal AI Trading Assistant Backend...")

    // 1. Initialize Database
    DatabaseFactory.init(environment.config)

    // 2. Setup Dependency Injection
    val appModule = module {
        single<BrokerGateway> { BrokerFactory.createGateway() }
    }

    install(Koin) {
        modules(appModule)
    }

    val brokerGateway by inject<BrokerGateway>()

    // 3. Configure Plugins
    configureSerialization()
    configureSockets()
    configureStatusPages()
    configureCors()
    configureRouting(brokerGateway)

    val port = environment.config.propertyOrNull("ktor.deployment.port")?.getString() ?: "8085"
    logger.info("Personal AI Trading Assistant Backend initialized successfully on port $port.")

    // 4. Auto-Run Scanner across 35+ Stock Universe on Startup
    launch(Dispatchers.IO) {
        try {
            logger.info("Executing initial startup universe scan across ${StrategyEngines.ACTIVE_UNIVERSE.size} stocks...")
            val newSignals = StrategyEngines.runAndPersistUniverseScan()
            logger.info("Startup market scan complete: generated $newSignals high-conviction buy signals.")
        } catch (e: Exception) {
            logger.warn("Initial startup scan encountered error: ${e.message}")
        }
    }
}
