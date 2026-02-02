package com.example.poketgc_api

import AuthViewModel
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poketgc_api.Data.AuthManager
import com.example.poketgc_api.Data.ManagerAjustes
import com.example.poketgc_api.Data.UsuarioEntidadLista
import com.example.poketgc_api.Data.local.AppDatabase
import com.example.poketgc_api.Data.local.PokemonDAO
import com.example.poketgc_api.Data.model.PokeCard
import com.example.poketgc_api.Data.remote.TcgDexApi
import com.example.poketgc_api.ui.Authenticator.PantallaLogin
import com.example.poketgc_api.ui.Pantalla.CameraPantalla
import com.example.poketgc_api.ui.Pantalla.PokemonPantalla
import com.example.poketgc_api.ui.theme.PokeTGC_APITheme
import com.example.poketgc_api.ui.viewmodels.AuthViewModelFactory
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Actividad principal de la aplicación PokeTGC API.
 * Se encarga de inicializar la base de datos, el gestor de preferencias y configurar el tema.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Inicialización de Gestores y Base de Datos
        val authManager = AuthManager(this)
        val settingsManager = ManagerAjustes(this)
        val database = AppDatabase.getDatabase(this)
        val dao = database.pokemonDao()

        setContent {
            // 2. Observar estados globales
            val isDarkMode by settingsManager.isDarkMode.collectAsState(initial = false)
            val scope = rememberCoroutineScope()

            // 3. Setup del ViewModel de Autenticación
            val authVm: AuthViewModel = viewModel(factory = AuthViewModelFactory(authManager))
            val authState by authVm.uiState.collectAsState()

            PokeTGC_APITheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // 4. Lógica de Navegación Condicional
                    if (!authState.isLoggedIn) {
                        // Si no está logueado, mostramos la pantalla de acceso
                        PantallaLogin(
                            estado = authState,
                            onGoogleSignInClick = { authVm.loginWithGoogle() }
                        )
                    } else {
                        // Si está logueado, entramos a la App principal
                        PokemonApp(
                            isDarkMode = isDarkMode,
                            onDarkModeToggle = { enabled ->
                                scope.launch { settingsManager.setDarkMode(enabled) }
                            },
                            dao = dao,
                            userName = authState.userName ?: "Entrenador",
                            onLogout = { authVm.logout() }
                        )
                    }
                }
            }
        }
    }

    /**
     * Enumeración para controlar la navegación entre las diferentes pantallas.
     */
    enum class Screen {
        Home, MyLists, ViewList, EditList, Camera
    }

    /**
     * Clase de ayuda para manejar las listas del usuario en la interfaz.
     * Vincula una entidad de la base de datos con una lista reactiva de cartas.
     */
    class UserListUI(
        val entity: UsuarioEntidadLista,
        val cards: MutableList<PokeCard> = mutableStateListOf()
    )

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun PokemonApp(
        isDarkMode: Boolean,
        onDarkModeToggle: (Boolean) -> Unit,
        dao: PokemonDAO,
        userName: String,
        onLogout: () -> Unit
    ) {
        // ESTADOS DE DATOS
        var cards by remember { mutableStateOf<List<PokeCard>>(emptyList()) } // Cartas descargadas de la API
        val userLists =
            remember { mutableStateListOf<UserListUI>() } // Listas del usuario cargadas de Room
        var activeList by remember { mutableStateOf<UserListUI?>(null) } // Lista seleccionada actualmente

        // ESTADOS DE UI
        var isLoading by remember { mutableStateOf(true) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var isAscending by remember { mutableStateOf(true) }
        var currentScreen by remember { mutableStateOf(Screen.Home) }

        // ESTADOS DE FILTRO Y BÚSQUEDA
        var searchQuery by remember { mutableStateOf("") }
        var showFilterDialog by remember { mutableStateOf(false) }
        var selectedRarity by remember { mutableStateOf("Todas") }
        var selectedType by remember { mutableStateOf("Todos") }

        var showNewListDialog by remember { mutableStateOf(false) }
        var newListName by remember { mutableStateOf("") }

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        // Configuración de Retrofit para conectar con la API de TCGdex
        val retrofit = remember {
            Retrofit.Builder()
                .baseUrl("https://api.tcgdex.net/v2/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        val api = remember { retrofit.create(TcgDexApi::class.java) }

        // EFECTO: Carga inicial de cartas desde la API
        LaunchedEffect(Unit) {
            try {
                cards = api.getAllCard().take(200)
                isLoading = false
            } catch (e: Exception) {
                errorMessage = e.message
                isLoading = false
            }
        }

        // EFECTO: Sincronización en tiempo real con la base de datos Room
        LaunchedEffect(Unit) {
            dao.getAllLists().collect { entities ->
                userLists.clear()
                entities.forEach { entity ->
                    val uiList = UserListUI(entity)
                    userLists.add(uiList)
                    // Cargamos las cartas asociadas a cada lista
                    launch {
                        dao.getCardsForList(entity.id).collect { cardEntities ->
                            uiList.cards.clear()
                            uiList.cards.addAll(cardEntities.map {
                                PokeCard(
                                    it.cardId,
                                    it.localId,
                                    it.nombre,
                                    it.imagen,
                                    it.rarity,
                                    it.types?.split(",")
                                )
                            })
                        }
                    }
                }
            }
        }

        // LÓGICA: Filtrado y ordenación de la lista mostrada
        val filteredAndSortedCards =
            remember(cards, isAscending, searchQuery, selectedRarity, selectedType) {
                cards.filter { card ->
                    val matchesSearch =
                        searchQuery.isEmpty() || (card.nombre?.contains(
                            searchQuery,
                            ignoreCase = true
                        )
                            ?: false)
                    val matchesRarity = selectedRarity == "Todas" || card.rarity == selectedRarity
                    val matchesType =
                        selectedType == "Todos" || (card.types?.contains(selectedType) ?: false)
                    val isNotUnown = card.nombre != "Unown" && !card.imagen.isNullOrEmpty()
                    matchesSearch && matchesRarity && matchesType && isNotUnown
                }.let { list ->
                    if (isAscending) list.sortedBy { it.localId }
                    else list.sortedByDescending { it.localId }
                }
            }

        // Listas dinámicas para los filtros
        val rarities =
            remember(cards) { listOf("Todas") + cards.mapNotNull { it.rarity }.distinct().sorted() }
        val types = remember(cards) {
            listOf("Todos") + cards.flatMap { it.types ?: emptyList() }.distinct().sorted()
        }

        // DIÁLOGO DE FILTROS
        if (showFilterDialog) {
            AlertDialog(
                onDismissRequest = { showFilterDialog = false },
                title = { Text("Filtros") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Rareza", style = MaterialTheme.typography.titleSmall)
                        rarities.forEach { rarity ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedRarity = rarity }) {
                                RadioButton(
                                    selected = selectedRarity == rarity,
                                    onClick = { selectedRarity = rarity })
                                Text(rarity)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Tipo", style = MaterialTheme.typography.titleSmall)
                        types.forEach { type ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedType = type }) {
                                RadioButton(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type })
                                Text(type)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showFilterDialog = false
                    }) { Text("Aceptar") }
                }
            )
        }

        // DIÁLOGO: Creación de nueva lista
        if (showNewListDialog) {
            AlertDialog(
                onDismissRequest = { showNewListDialog = false },
                title = { Text("Nueva Lista") },
                text = {
                    TextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        placeholder = { Text("Nombre de la lista") })
                },
                confirmButton = {
                    Button(onClick = {
                        if (newListName.isNotBlank()) {
                            scope.launch {
                                dao.insertList(UsuarioEntidadLista(name = newListName))
                                newListName = ""
                                showNewListDialog = false
                            }
                        }
                    }) { Text("Crear") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showNewListDialog = false
                    }) { Text("Cancelar") }
                }
            )
        }

        // MENÚ LATERAL (Navigation Drawer)
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Text(
                        text = "Hola, $userName",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleMedium
                    )

                    NavigationDrawerItem(
                        label = { Text("Escanear Carta") },
                        selected = currentScreen == Screen.Camera,
                        onClick = {
                            currentScreen = Screen.Camera
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Default.CameraAlt, null) }
                    )

                    NavigationDrawerItem(
                        label = { Text("Mis Listas (${userLists.size})") },
                        selected = currentScreen == Screen.MyLists,
                        onClick = {
                            currentScreen = Screen.MyLists
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(Icons.Default.List, null) }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    // Interruptor de Modo Oscuro
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            null
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Modo Oscuro")
                        Spacer(modifier = Modifier.weight(1f))
                        Switch(checked = isDarkMode, onCheckedChange = onDarkModeToggle)
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = {
                                // Control de retroceso según la pantalla actual
                                when (currentScreen) {
                                    Screen.Camera -> currentScreen = Screen.Home
                                    Screen.ViewList -> currentScreen = Screen.MyLists
                                    Screen.EditList -> currentScreen = Screen.ViewList
                                    else -> scope.launch { drawerState.open() }
                                }
                            }) {
                                Icon(
                                    if (currentScreen != Screen.Home && currentScreen != Screen.MyLists)
                                        Icons.Default.ArrowBack else Icons.Default.Menu,
                                    null,
                                    tint = Color.White

                                )
                            }
                        },
                        title = {
                            if (currentScreen == Screen.EditList) {
                                // Barra de búsqueda en modo edición
                                TextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = {
                                        Text(
                                            "Buscar...",
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                    },
                                    singleLine = true,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        cursorColor = Color.White,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                            } else {
                                Text(
                                    if (currentScreen == Screen.ViewList) activeList?.entity?.name
                                        ?: "Lista" else "PokeTGC API", color = Color.White
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF4CAF50)),
                        actions = {
                            // Filtros y ordenación disponibles en Inicio y Edición
                            if (currentScreen == Screen.Home || currentScreen == Screen.EditList) {
                                IconButton(onClick = {
                                    showFilterDialog = true
                                }) { Icon(Icons.Default.FilterList, null, tint = Color.White) }
                                IconButton(onClick = {
                                    isAscending = !isAscending
                                }) {
                                    Icon(
                                        if (isAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                        null,
                                        tint = Color.White
                                    )
                                }
                            } else if (currentScreen == Screen.ViewList) {
                                // Botón para entrar en modo edición desde una lista
                                IconButton(onClick = {
                                    currentScreen = Screen.EditList
                                }) { Icon(Icons.Default.Add, null, tint = Color.White) }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    // Botón para crear nueva lista (solo en Mis Listas)
                    if (currentScreen == Screen.MyLists) {
                        ExtendedFloatingActionButton(
                            onClick = { showNewListDialog = true },
                            icon = { Icon(Icons.Default.Create, null) },
                            text = { Text("Nueva Lista") },
                            containerColor = Color(0xFF4CAF50),
                            contentColor = Color.White
                        )
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    when (currentScreen) {
                        Screen.Camera -> {
                            CameraPantalla()
                        }
                        // PANTALLA: Inicio (Explorar todas las cartas)
                        Screen.Home -> {
                            if (isLoading) CircularProgressIndicator(
                                Modifier.align(Alignment.Center),
                                color = Color(0xFF4CAF50)
                            )
                            else LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(8.dp)
                            ) {
                                items(items = filteredAndSortedCards) { card ->
                                    PokemonPantalla(
                                        pokeCard = card,
                                        isAdded = false,
                                        onToggleList = {})
                                }
                            }
                        }
                        // PANTALLA: Gestión de Listas (Vista de carpetas)
                        Screen.MyLists -> {
                            LazyColumn(
                                Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            ) {
                                items(items = userLists) { list ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clickable {
                                                activeList = list; currentScreen = Screen.ViewList
                                            }) {
                                        Row(
                                            Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.Folder,
                                                null,
                                                tint = Color(0xFF4CAF50)
                                            )
                                            Spacer(Modifier.width(16.dp))
                                            Column {
                                                Text(list.entity.name); Text(
                                                "${list.cards.size} cartas",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            }
                                            Spacer(Modifier.weight(1f))
                                            // Borrar lista de la base de datos
                                            IconButton(onClick = {
                                                scope.launch {
                                                    dao.deleteList(
                                                        list.entity
                                                    )
                                                }
                                            }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    null,
                                                    tint = Color.Gray
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // PANTALLA: Visualización de una lista (Contenido guardado)
                        Screen.ViewList -> {
                            activeList?.let { list ->
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(8.dp)
                                ) {
                                    items(items = list.cards) { card ->
                                        PokemonPantalla(
                                            pokeCard = card,
                                            isAdded = true,
                                            onToggleList = { selected ->
                                                scope.launch {
                                                    val cardId = selected.id ?: return@launch
                                                    dao.deleteCardFromList(list.entity.id, cardId)
                                                }
                                            }
                                        )

                                    }
                                }
                            }
                        }
                        // PANTALLA: Edición de lista (Añadir/Quitar cartas de Room)
                        Screen.EditList -> {
                            activeList?.let { list ->
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(8.dp)
                                ) {
                                    items(items = filteredAndSortedCards) { card ->
                                        val inList = list.cards.any { it.id == card.id }
                                        PokemonPantalla(
                                            pokeCard = card,
                                            isAdded = inList,
                                            onToggleList = { selected ->
                                                scope.launch {
                                                    val cardId = selected.id ?: return@launch

                                                    if (inList) {
                                                        dao.deleteCardFromList(
                                                            list.entity.id,
                                                            cardId
                                                        )
                                                    } else {
                                                        selected.localId?.let {
                                                            dao.insertCard(
                                                                com.example.poketgc_api.Data.local.ListCardEntity(
                                                                    listId = list.entity.id,
                                                                    cardId = cardId,
                                                                    localId = it,
                                                                    nombre = selected.nombre,
                                                                    imagen = selected.imagen,
                                                                    rarity = selected.rarity,
                                                                    types = selected.types?.joinToString(
                                                                        ","
                                                                    )
                                                                )
                                                            )
                                                        }


                                                    }
                                                }
                                            }
                                        )

                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
