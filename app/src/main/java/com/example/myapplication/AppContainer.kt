package com.example.myapplication

import android.app.Application
import android.content.Context
import com.example.myapplication.data.local.SessionStore
import com.example.myapplication.data.remote.Network
import com.example.myapplication.data.repo.*

/** Inyección de dependencias manual (suficiente para este proyecto, sin Hilt). */
class AppContainer(context: Context) {
    val session = SessionStore(context)
    private val network = Network { session.token }
    val auth = AuthRepository(network.auth, session)
    val workshops = WorkshopRepository(network.workshops)
    val catalog = CatalogRepository(network.catalog)
    val inspiration = InspirationRepository(network.meals)
    val videoUploader = VideoUploader(context, network.workshops, network)
}

class MasterApp : Application() {
    lateinit var container: AppContainer
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
