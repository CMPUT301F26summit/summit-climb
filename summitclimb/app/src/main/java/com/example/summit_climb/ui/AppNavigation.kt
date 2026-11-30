package com.example.summit_climb.ui


import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.summit_climb.ui.owner.ManageCampsiteScreen
import com.example.summit_climb.ui.owner.ManageQRCodeScreen
import com.example.summit_climb.controller.OwnerCampsiteController
import com.example.summit_climb.ui.owner.OwnerCampsiteDetails
import com.example.summit_climb.ui.owner.OwnerCampsites
import com.example.summit_climb.ui.owner.OwnerEditCampsite
import com.example.summit_climb.ui.owner.OwnerRegisterCampsite
import com.example.summit_climb.ui.entrant.ProfileScreen
import com.example.summit_climb.controller.CampsiteSearchController
import com.example.summit_climb.controller.EntrantLotteryController
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.CampsiteFilter
import com.example.summit_climb.model.Lottery
import com.example.summit_climb.ui.entrant.CampsiteDetailsScreen
import com.example.summit_climb.ui.entrant.CampsiteListScreen
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.summit_climb.ui.entrant.ReservationContent
import com.example.summit_climb.ui.entrant.ReservationUiInfo
import com.example.summit_climb.ui.entrant.millisToLocalDate
import com.example.summit_climb.ui.entrant.nightsFromRanges
import com.example.summit_climb.ui.owner.SentNotificationsScreen
import com.example.summit_climb.controller.ReservationController
import com.example.summit_climb.ui.owner.CreateLotteryContent
import com.example.summit_climb.ui.owner.LotteryCampsiteOption
import com.example.summit_climb.data.UserRepository


//testing (ignore, just to show ui)
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.summit_climb.controller.NotificationController
import com.example.summit_climb.controller.OwnerLotteryController
import com.example.summit_climb.controller.OwnerNotificationController
import com.example.summit_climb.ui.entrant.MyLotteriesScreen
import com.example.summit_climb.ui.entrant.MyReservationsText
import com.example.summit_climb.model.WaitlistResult
import com.example.summit_climb.model.WaitlistEntry
import com.example.summit_climb.ui.entrant.NotificationsScreen
import com.example.summit_climb.ui.owner.WaitlistScreen
import com.example.summit_climb.ui.owner.OwnerReservationsFromFirestore
import com.example.summit_climb.controller.OwnerReservationController
import com.example.summit_climb.controller.ProfileController
import com.example.summit_climb.model.LotteryStatus
import java.util.Locale
import com.example.summit_climb.model.Reservation
import com.example.summit_climb.ui.entrant.MyReservationUiItem
import com.example.summit_climb.ui.entrant.MyReservationsContent
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import com.example.summit_climb.ui.entrant.PoliciesScreen
import com.example.summit_climb.ui.entrant.PolicyDetailsScreen
import com.example.summit_climb.model.Notification
import com.example.summit_climb.ui.owner.OwnerReservationDetailsScreen
import com.example.summit_climb.controller.ConversationController

/**
 * Purpose: Manages navigation between entrant and owner screens.
 * Connects screens to controllers and handles navigation arguments,
 * user actions and the bottom navigation bar.
 */

val campsiteIdArgs = listOf(
    navArgument(Routes.CAMPSITE_ID_ARG) { type = NavType.StringType }
)

/**
 * Retrieves the campsite ID from the navigation arguments.
 *
 * @return the campsite ID, or an empty string if unavailable.
 */

fun NavBackStackEntry.campsiteId(): String {
    return arguments?.getString(Routes.CAMPSITE_ID_ARG).orEmpty()
}

/**
 * All app's screens and how to get between them.
 * Every screen shows [AppBottomBar] at the bottom
 * The app opens on the campsite list.
 *
 * @param searchController: passed to campsite list and details screens.
 * @param lotteryController: passed to campsite details and My Lotteries screens.
 * @param currentUserId: [com.example.summit_climb.model.User.userId] of person using the app.
 * @param ownerCampsiteController: manages the owner's campsite listings.
 * @param notificationController: manages user notifications.
 * @param reservationController: manages owner reservations.
 * @param ownerLotteryController: manages the owner's lotteries.
 * @param entrantReservationController: manages entrant reservations.
 * @param ownerNotificationController: retrieves notifications sent by owners.
 * @param userRepository: provides user information.
 * @param onOpenAdmin: called when the user opens the admin section.
 */
@Composable
fun AppNavigation(
    searchController: CampsiteSearchController,
    lotteryController: EntrantLotteryController,
    currentUserId: String,
    ownerCampsiteController: OwnerCampsiteController,
    notificationController: NotificationController,
    reservationController: OwnerReservationController,
    ownerLotteryController: OwnerLotteryController,
    entrantReservationController: ReservationController,
    ownerNotificationController: OwnerNotificationController,
    userRepository: UserRepository,
    onOpenAdmin: () -> Unit = {}
){
    val navController = rememberNavController()
    val profileController: ProfileController = viewModel()
    val conversationController = remember { ConversationController() }

    DisposableEffect(
        profileController.profileLoaded,
        profileController.notificationsStatus
    ) {
        if (profileController.profileLoaded && profileController.notificationsStatus) {
            notificationController.startListening()
        } else {
            notificationController.stopListening()
        }

        onDispose {
            notificationController.stopListening()
        }
    }

    Scaffold(
        containerColor = Color(0xFFCFE7F5),
        bottomBar = {
            if (navController.currentBackStackEntryAsState().value?.destination?.route
                != Routes.HOME_SCREEN) {
                AppBottomBar(navController)
            }
        }
    ){ innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME_SCREEN,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {

            composable(Routes.HOME_SCREEN) { HomeScreen(navController, onAdminClick = onOpenAdmin) }

            // test
            composable(Routes.MY_RESERVATIONS) {
                var reservations by remember(currentUserId) {
                    mutableStateOf<List<MyReservationUiItem>>(emptyList())
                }

                var message by remember { mutableStateOf("") }

                LaunchedEffect(currentUserId) {
                    entrantReservationController.getReservationsByEntrant(
                        entrantId = currentUserId,
                        onSuccess = { results ->
                            results.forEach { reservation ->
                                val today = LocalDate.now()

                                val isExpired = runCatching {
                                    LocalDate.parse(reservation.endDate).isBefore(today)
                                }.getOrDefault(false)

                                if (reservation.status == "ACTIVE" && isExpired) {
                                    val campsiteName = searchController.campsiteDetails(
                                        reservation.campsiteId
                                    )?.name ?: "Unknown campsite"

                                    reservationController.completeReservation(
                                        reservation = reservation,
                                        campsiteName = campsiteName,
                                        onSuccess = {
                                            android.util.Log.d(
                                                "RatingRequest",
                                                "Completed reservation: " + reservation.id
                                            )
                                        },
                                        onFailure = { error ->
                                            android.util.Log.e(
                                                "RatingRequest",
                                                "Could not complete reservation: " + reservation.id,
                                                error
                                            )
                                        }
                                    )
                                }
                            }

                            reservations = results.map { reservation ->
                                val campsite = searchController.campsiteDetails(
                                    reservation.campsiteId
                                )

                                val nights = runCatching {
                                    ChronoUnit.DAYS.between(
                                        LocalDate.parse(reservation.startDate),
                                        LocalDate.parse(reservation.endDate)
                                    ).toInt()
                                }.getOrDefault(0)

                                MyReservationUiItem(
                                    reservationId = reservation.id,
                                    campsiteName = campsite?.name ?: "Unknown campsite",
                                    location = campsite?.location ?: "Unknown location",
                                    dates = "${reservation.startDate} – ${reservation.endDate}",
                                    nights = nights,
                                    total = reservation.totalPrice?.let {
                                        String.format(Locale.US, "$%.2f", it)
                                    } ?: "Unavailable",
                                    status = if (
                                        reservation.status == "ACTIVE" &&
                                        LocalDate.parse(reservation.endDate).isBefore(LocalDate.now())
                                    ) {
                                        MyReservationsText.COMPLETED
                                    } else {
                                        reservation.status
                                    },
                                    campsiteId = reservation.campsiteId
                                )
                            }
                        },
                        onFailure = { error ->
                            message = error.message ?: "Failed to load reservations"
                        }
                    )
                }

                MyReservationsContent(
                    reservations = reservations,
                    message = message,
                    onMessageShown = { message = "" },
                    onCancel = { id ->
                        val selected = reservations.find {
                            it.reservationId == id
                        }

                        if (selected != null) {
                            entrantReservationController.cancelReservation(
                                reservationId = id,
                                entrantId = currentUserId,
                                campsiteId = selected.campsiteId,
                                onSuccess = {
                                    reservations = reservations.map {
                                        if (it.reservationId == id) {
                                            it.copy(status = MyReservationsText.CANCELLED)
                                        } else {
                                            it
                                        }
                                    }
                                    message = "Your reservation at ${selected.campsiteName} has been cancelled."
                                },
                                onFailure = { error ->
                                    message = error.message ?: "Failed to cancel reservation"
                                }
                            )
                        }
                    }
                )
            }

            composable(Routes.MY_LOTTERIES) {
                MyLotteriesScreen(
                    navController = navController,
                    lotteryController = lotteryController,
                    searchController = searchController
                )
            }

            // test
            composable(Routes.PROFILE) {
                ProfileScreen(
                    navController = navController,
                    controller = profileController
                )
            }

            composable(
                route = Routes.MANAGE_QR_CODE,
                arguments = campsiteIdArgs
            ) { entry ->
                ManageQRCodeScreen(
                    navController = navController,
                    campsiteID = entry.campsiteId()
                )
            }

            composable(Routes.MESSAGES) {

                var messages by remember(currentUserId) {
                    mutableStateOf<List<Notification>>(emptyList())
                }
                var error by remember { mutableStateOf("") }
                val conversations = conversationController.groupConversations(
                    messages,
                    currentUserId
                )

                DisposableEffect(currentUserId) {
                    val stopListening = conversationController.getUserMessages(
                        currentUserId = currentUserId,
                        onMessages = { messages = it },
                        onFailure = {
                            error = it.message ?: "Unable to load messages"
                        }
                    )
                    onDispose {
                        stopListening()
                    }
                }

                MessagesScreen(
                    currentUserId = currentUserId,
                    conversations = conversations,
                    getUserName = { userId ->
                        val user = userRepository.users.find {
                            it.userId == userId
                        }

                        if (user != null && user.name.isNotBlank()) {
                            user.name
                        } else {
                            "Unknown user"
                        }
                    },
                    getCampsiteName = { campsiteId ->
                        val campsite = searchController.campsiteDetails(campsiteId)

                        if (campsite != null) {
                            campsite.name
                        } else {
                            "Unknown campsite"
                        }
                    },
                    onConversationClick = { campsiteId, recipientId ->
                        navController.navigate(
                            Routes.conversation(campsiteId, recipientId)
                        )
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    error = error
                )
            }

            // ----- Entrant screens -------  //
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    controller = notificationController,
                    navController = navController,
                    notificationsEnabled = profileController.notificationsStatus,
                    onEnableNotifications = {
                        profileController.setNotifications(true)
                    },
                    searchController = searchController,
                    entrantReservationController = entrantReservationController,
                    currentUserId = currentUserId
                )
            }

            composable(Routes.POLICIES) { PoliciesScreen(navController) }
            composable("policy_details/{code}") { entry ->
                PolicyDetailsScreen(
                    policyCode = entry.arguments?.getString("code").orEmpty(),
                    navController = navController
                )
            }

            // test
            composable(Routes.CAMPSITE_LIST) {
                CampsiteListScreen(navController, searchController)
            }

            // test
            composable(
                route = Routes.CAMPSITE_DETAILS,
                arguments = campsiteIdArgs
            ) { backStackEntry ->
                CampsiteDetailsScreen(
                    navController = navController,
                    campsiteId = backStackEntry.campsiteId(),
                    currentUserId = currentUserId,
                    searchController = searchController,
                    lotteryController = lotteryController
                )
            }

            composable(Routes.OWNER_CAMPSITES) {
                // every campsite this owner listed, whatever its status (from Firestore)
                var myCampsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
                LaunchedEffect(currentUserId) {
                    ownerCampsiteController.listCampsites(
                        currentUserId,
                        onSuccess = { myCampsites = it },
                        onFailure = { error -> Log.e("OwnerCampsites", error.message ?: "failed") }
                    )
                }

                // approved campsites from the live list
                val approvedCampsites = searchController
                    .search("", CampsiteFilter())
                    .filter { it.ownerId == currentUserId }

                // join the two lists, keeping ONE copy of each campsite.
                val allMyCampsites = (myCampsites + approvedCampsites).distinctBy { it.id }

                val lotteryStatusMap = mutableMapOf<String, LotteryStatus?>()
                for (campsite in allMyCampsites) {
                    val lottery = ownerLotteryController.lotteryForCampsite(currentUserId, campsite.id)
                    lotteryStatusMap[campsite.id] = lottery?.status
                }

                OwnerCampsites(
                    navController = navController,
                    campsites = allMyCampsites,
                    lotteryStatus = lotteryStatusMap
                )
            }

            // test
            composable(
                route = Routes.OWNER_CAMPSITE_DETAILS,
                arguments = campsiteIdArgs
            ) { backStackEntry ->
                val id = backStackEntry.campsiteId()

                val campsite = searchController.campsiteDetails(id)
                    ?: searchController.search("", CampsiteFilter())
                        .find { it.id == id }

                var reservationDates by remember(id) {
                    mutableStateOf<List<String>>(emptyList())
                }

                LaunchedEffect(id) {
                    entrantReservationController.getBookedDates(
                        campsiteId = id,
                        onSuccess = { ranges ->
                            val dates = mutableSetOf<String>()

                            ranges.forEach { (start, end) ->
                                var date = LocalDate.parse(start)
                                val checkout = LocalDate.parse(end)

                                while (date.isBefore(checkout)) {
                                    dates.add(date.toString())
                                    date = date.plusDays(1)
                                }
                            }

                            reservationDates = dates.toList()
                        },
                        onFailure = { error ->
                            Log.e(
                                "OwnerCalendar",
                                "Failed to load booked dates",
                                error
                            )
                        }
                    )
                }

                if (campsite == null) {
                    Text(
                        text = "Loading...",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    val lottery = ownerLotteryController.lotteryForCampsite(
                        ownerId = currentUserId,
                        campsiteId = campsite.id
                    )
                    OwnerCampsiteDetails(
                        navController = navController,
                        campsite = campsite.copy(
                            bookedDates = (
                                    campsite.bookedDates + reservationDates
                                    ).distinct()
                        ),
                        lotteryStatus = lottery?.status
                    )
                }
            }

            // test
            composable(
                route = Routes.OWNER_EDIT_CAMPSITE,
                arguments = campsiteIdArgs
            ) { backStackEntry ->
                val campsite = searchController.campsiteDetails(backStackEntry.campsiteId())
                if (campsite == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                    Text("Loading...", modifier = Modifier.padding(16.dp))
                } else {
                    OwnerEditCampsite(
                        navController = navController,
                        campsite = campsite,
                        saveCampsite = { updated ->
                            ownerCampsiteController.editCampsite(
                                ownerId = campsite.ownerId,
                                editCampsite = updated,
                                onSuccess = {
                                    Log.d("EditCampsite", "saved")
                                    navController.popBackStack()
                                },
                                onFailure = { error ->
                                    Log.e("EditCampsite", error.message ?: "failed save")
                                }
                            )
                        },
                        deleteCampsite = { toDelete ->
                            ownerCampsiteController.deleteCampsite(
                                ownerId = currentUserId,
                                campsiteId = toDelete.id,
                                onSuccess = {
                                    Log.d("EditCampsite", "deleted")
                                    navController.popBackStack()
                                },
                                onFailure = { error ->
                                    Log.e("EditCampsite", error.message ?: "failed delete")
                                }
                            )
                        }
                    )
                }
            }

            // test
            composable(Routes.OWNER_REGISTER_CAMPSITE) {
                OwnerRegisterCampsite(
                    navController = navController,
                    campsite = Campsite(),
                    registerCampsite = { newCampsite ->
                        ownerCampsiteController.registerCampsite(
                            ownerId = currentUserId,
                            campsite = newCampsite,
                            imageUri = null,
                            onSuccess = { Log.e("Register", "succeeded") },
                            onFailure = { error -> Log.e("Register", error.message ?: "failed") }
                        )
                    }
                )
            }

            // test

            composable(
                route = Routes.OWNER_MANAGE_CAMPSITE,
                arguments = campsiteIdArgs
            ) { backStackEntry ->

                val campsite = searchController.campsiteDetails(backStackEntry.campsiteId())

                if (campsite == null) {
                    Text("Loading...", modifier = Modifier.padding(16.dp))
                } else {
                    val lottery = ownerLotteryController.lotteryForCampsite(
                        ownerId = currentUserId,
                        campsiteId = campsite.id
                    )

                    val lotteryStatus = when (lottery?.status) {
                        LotteryStatus.OPEN -> ownerLotteryController.statusLabel(lottery)
                        LotteryStatus.DRAWN -> "Winners Drawn"
                        LotteryStatus.CLOSED -> "Closed"
                        null -> "No Lottery"
                    }

                    val entrantCount = lottery?.entrantCount ?: 0

                    var activeReservations by remember(campsite.id) {
                        mutableIntStateOf(0)
                    }
                    LaunchedEffect(campsite.id) {
                        reservationController.getReservationsByCampsite(
                            campsiteId = campsite.id,
                            onSuccess = { reservations ->
                                activeReservations = reservations.count {
                                    it.status == "ACTIVE" &&
                                            !LocalDate.parse(it.endDate)
                                                .isBefore(LocalDate.now())
                                }
                            },
                            onFailure = { error ->
                                Log.e(
                                    "AppNavigation",
                                    "Failed to load campsite reservations",
                                    error
                                )
                            }
                        )
                    }
                    ManageCampsiteScreen(
                        navController = navController,
                        campsiteId = campsite.id,
                        campsiteName = campsite.name,
                        location = campsite.location,
                        lotteryStatus = lotteryStatus,
                        activeReservations = activeReservations,
                        entrantCount = entrantCount
                    )
                }
            }


            // List in Lottery: create or edit a lottery for the owner's campsites (F7)
            composable(
                route = Routes.OWNER_LIST_LOTTERY,
                arguments = campsiteIdArgs
            ) { backStackEntry ->
                val campsiteId = backStackEntry.campsiteId()
                var myCampsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
                var message by remember { mutableStateOf("") }
                var saving by remember { mutableStateOf(false) }

                LaunchedEffect(currentUserId) {
                    ownerCampsiteController.listCampsites(
                        currentUserId,
                        onSuccess = { myCampsites = it },
                        onFailure = { error -> message = error.message ?: "Couldn't load your campsites" }
                    )
                }

                // the campsite we came from is always an option, even before listCampsites loads
                val cameFrom = searchController.campsiteDetails(campsiteId)
                val options = ArrayList<LotteryCampsiteOption>()
                if (cameFrom != null) {
                    options.add(LotteryCampsiteOption(cameFrom.id, cameFrom.name))
                }
                for (campsite in myCampsites) {
                    if (campsite.id != campsiteId) {
                        options.add(LotteryCampsiteOption(campsite.id, campsite.name))
                    }
                }

                // an open lottery for this campsite means we're editing it
                val existing = ownerLotteryController
                    .lotteryForCampsite(currentUserId, campsiteId)
                    ?.takeIf { it.status == LotteryStatus.OPEN }

                CreateLotteryContent(
                    campsites = options,
                    existing = existing,
                    preselectedCampsiteId = campsiteId,
                    message = message,
                    saving = saving,
                    onBack = { navController.popBackStack() },
                    onSave = { lottery ->
                        saving = true
                        message = ""
                        val withOwner = lottery.copy(ownerId = currentUserId)
                        val done = {
                            saving = false
                            navController.popBackStack()
                            Unit
                        }
                        val failed = { error: Exception ->
                            saving = false
                            message = error.message ?: "Couldn't save the lottery"
                        }
                        if (existing == null) {
                            ownerLotteryController.createLottery(withOwner, onSuccess = done, onFailure = failed)
                        } else {
                            ownerLotteryController.editLottery(withOwner, onSuccess = done, onFailure = failed)
                        }
                    }
                )
            }

            // Owner screens, uncomment when ready to use. Each route constant already exists in Routes.
            composable(
                route = Routes.OWNER_WAITLIST,
                arguments = campsiteIdArgs
            ) { backStackEntry ->
                WaitlistScreen(
                    campsiteId = backStackEntry.campsiteId(),
                    currentUserId = currentUserId,
                    searchController = searchController,
                    ownerLotteryController = ownerLotteryController,
                    notificationController = notificationController,
                    onBack = { navController.popBackStack()
                    }
                )
            }

            composable(
                route = Routes.OWNER_SENT_NOTIFICATIONS,
                arguments = campsiteIdArgs
            ) { backStackEntry ->

                val id = backStackEntry.campsiteId()

                val campsite = searchController.campsiteDetails(id)
                    ?: searchController.search("", CampsiteFilter())
                        .find { it.id == id }

                if (campsite == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Loading...")
                    }
                } else {
                    LaunchedEffect(currentUserId) {
                        notificationController.startListeningForSent()
                    }
                    DisposableEffect(currentUserId) {
                        onDispose {
                            notificationController.stopListeningForSent()
                        }
                    }

                    SentNotificationsScreen(
                        campsiteId = id,
                        campsiteName = campsite.name,
                        currentUserId = currentUserId,
                        notifications = notificationController.sentNotifications,
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable(
                route = Routes.OWNER_ACTIVE_RESERVATIONS,
                arguments = campsiteIdArgs

            ) { backStackEntry ->

                val id = backStackEntry.campsiteId()

                val campsite = searchController.campsiteDetails(id)
                    ?: searchController.search("", CampsiteFilter())
                        .find { it.id == id }

                if (campsite == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Loading...",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                } else {
                    OwnerReservationsFromFirestore(
                        campsiteId = id,
                        campsiteName = searchController.campsiteDetails(id)?.name ?: "your campsite",
                        controller = reservationController,
                        onReservationClick = { reservationId ->
                            navController.navigate(
                                Routes.OWNER_RESERVATION_DETAILS + "/$id/$reservationId"
                            )
                        },
                        onBackClick = {
                            navController.popBackStack()
                        }
                    )
                }
            }
            composable(
                route = Routes.OWNER_RESERVATION_DETAILS +
                        "/{campsiteId}/{reservationId}",
                arguments = listOf(
                    navArgument("campsiteId") {
                        type = NavType.StringType
                    },
                    navArgument("reservationId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->

                val campsiteId = entry.arguments
                    ?.getString("campsiteId").orEmpty()

                val reservationId = entry.arguments
                    ?.getString("reservationId").orEmpty()

                var reservation by remember {
                    mutableStateOf<Reservation?>(null)
                }

                var error by remember {
                    mutableStateOf<String?>(null)
                }

                LaunchedEffect(campsiteId, reservationId) {
                    reservationController.getReservationsByCampsite(
                        campsiteId = campsiteId,
                        onSuccess = { results ->
                            reservation = results.find {
                                it.id == reservationId
                            }

                            if (reservation == null) {
                                error = "Reservation not found"
                            }
                        },
                        onFailure = {
                            error = it.message ?: "Failed to load reservation"
                        }
                    )
                }

                val selected = reservation

                if (error != null) {
                    Text(error ?: "")
                } else if (selected == null) {
                    Text("Loading reservation...")
                } else {
                    val campsite = searchController.campsiteDetails(campsiteId)

                    val nights = ChronoUnit.DAYS.between(
                        LocalDate.parse(selected.startDate),
                        LocalDate.parse(selected.endDate)
                    ).toInt()

                    OwnerReservationDetailsScreen(
                        entrantName = selected.entrantName,
                        dates = "${selected.startDate} - ${selected.endDate}",
                        nights = nights,
                        guests = selected.guests,
                        totalPrice = selected.totalPrice?.let {
                            String.format(Locale.US, "$%.2f", it)
                        } ?: "Unavailable",
                        status = selected.status,
                        rulesAccepted = selected.rulesAccepted,
                        onBackClick = {navController.popBackStack()},
                        onConversationClick = { navController.navigate(
                            Routes.conversation(selected.campsiteId, selected.entrantId)
                        )
                        },

                        onMessageClick = { message ->
                            ownerNotificationController.messageEntrant(
                                ownerId = currentUserId,
                                entrantId = selected.entrantId,
                                campsiteId = selected.campsiteId,
                                message = message
                            )
                        },

                        onRejectClick = {
                            reservationController.rejectReservation(
                                reservationId = selected.id,
                                entrantId = selected.entrantId,
                                campsiteId = selected.campsiteId,
                                campsiteName = campsite?.name ?: "your campsite",
                                onSuccess = {
                                    navController.popBackStack()
                                },
                                onFailure = {
                                    error = it.message ?: "Rejection failed"
                                }
                            )
                        }
                    )
                }
            }

            composable(
                route = Routes.RESERVATION,
                arguments = listOf(
                    navArgument("lotteryId") { type = NavType.StringType }
                )
            ) { entry ->
                val lotteryId = entry.arguments?.getString("lotteryId").orEmpty()

                // the lottery the entrant won, and its campsite
                val lottery = lotteryController.getLottery(lotteryId)
                val campsiteId = lottery?.campsiteIds?.firstOrNull() ?: ""
                val campsite = searchController.campsiteDetails(campsiteId)

                // the entrant's entry (has it been reserved already?) and the booked nights
                var myEntry by remember(lotteryId) { mutableStateOf<WaitlistEntry?>(null) }
                var bookedNights by remember(campsiteId) { mutableStateOf<Set<LocalDate>>(emptySet()) }
                var message by remember { mutableStateOf("") }
                var isSaving by remember { mutableStateOf(false) }

                LaunchedEffect(lotteryId) {
                    lotteryController.getMyLotteries { entries ->
                        myEntry = entries.find { it.lotteryId == lotteryId }
                    }
                }

                LaunchedEffect(campsiteId) {
                    if (campsiteId.isNotBlank()) {
                        entrantReservationController.getBookedDates(
                            campsiteId = campsiteId,
                            onSuccess = { ranges -> bookedNights = nightsFromRanges(ranges) },
                            onFailure = { error -> Log.e("Reservation", "Failed to load booked dates", error) }
                        )
                    }
                }

                // wait until the lottery and campsite have loaded
                if (lottery == null || campsite == null) {
                    Text("Loading...", modifier = Modifier.padding(16.dp))
                    return@composable
                }

                // show the booking screen
                ReservationContent(
                    info = ReservationUiInfo(
                        lotteryId = lottery.id,
                        campsiteName = campsite.name,
                        location = campsite.location,
                        bookingStart = millisToLocalDate(lottery.bookingStart),
                        bookingEnd = millisToLocalDate(lottery.bookingEnd),
                        bookedDates = bookedNights,
                        reserved = myEntry?.result == WaitlistResult.RESERVED
                    ),
                    message = message,
                    onBackClick = { navController.popBackStack() },
                    onConfirm = { checkIn, checkOut ->
                        if (!isSaving) {
                            isSaving = true
                            message = ""

                            val nights = ChronoUnit.DAYS.between(checkIn, checkOut)
                            val entrantName = profileController.currentUser?.name ?: ""

                            entrantReservationController.createReservation(
                                campsiteId = campsite.id,
                                entrantId = currentUserId,
                                entrantName = entrantName,
                                startDate = checkIn.toString(),
                                endDate = checkOut.toString(),
                                guests = 1,
                                totalPrice = campsite.price * nights,
                                rulesAccepted = true,
                                onSuccess = {
                                    isSaving = false
                                    // mark the win as used so My Lotteries updates
                                    lotteryController.markReserved(lottery)
                                    navController.popBackStack()
                                },
                                onFailure = { error ->
                                    isSaving = false
                                    message = error.message ?: "Reservation failed"
                                    Log.e("Reservation", "Creation failed", error)
                                }
                            )
                        }
                    },
                    onDecline = {
                        // give the spot up
                        val entryToDecline = myEntry
                        if (entryToDecline == null) {
                            navController.popBackStack()
                        } else {
                            val problem = lotteryController.declineWonLottery(lottery, entryToDecline)
                            if (problem == null) {
                                navController.popBackStack()
                            } else {
                                message = problem
                            }
                        }
                    },
                    onGuidelinesClick = { navController.navigate(Routes.POLICIES) }
                )
            }

            composable(
                route = Routes.CONVERSATION,
                arguments = listOf(
                    navArgument("campsiteId") {
                        type = NavType.StringType
                    },
                    navArgument("recipientId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->

                val campsiteId = entry.arguments
                    ?.getString("campsiteId").orEmpty()

                val recipientId = entry.arguments
                    ?.getString("recipientId").orEmpty()

                val campsite =
                    searchController.campsiteDetails(campsiteId)

                Log.d(
                    "ConversationDebug",
                    "Current: $currentUserId, " +
                            "Recipient: $recipientId, " +
                            "Owner: ${campsite?.ownerId}, " +
                            "Campsite: $campsiteId"
                )
                if (
                    campsite == null ||
                    recipientId.isBlank() ||
                    (
                            currentUserId != campsite.ownerId &&
                                    recipientId != campsite.ownerId &&
                                    recipientId != currentUserId
                            )
                ) {
                    Text("Conversation unavailable")
                } else {

                    var messages by remember(campsiteId, recipientId) {
                        mutableStateOf<List<Notification>>(emptyList())
                    }

                    var isSending by remember { mutableStateOf(false) }

                    var error by remember { mutableStateOf("") }

                    DisposableEffect(currentUserId, recipientId, campsiteId) {
                        val stopListening =
                            conversationController.getConversationMessages(
                                currentUserId = currentUserId,
                                recipientId = recipientId,
                                campsiteId = campsiteId,
                                onMessages = { messages = it },
                                onFailure = { error = it.message ?: "Unable to load messages" }
                            )
                        onDispose {
                            stopListening()
                        }
                    }

                    ConversationScreen(
                        currentUserId = currentUserId,
                        recipientName = if (
                            recipientId == campsite.ownerId
                        ) {
                            "Campsite Owner"
                        } else {
                            "Entrant"
                        },
                        campsiteName = campsite.name,
                        messages = messages,
                        isSending = isSending,
                        error = error,
                        onBack = {navController.popBackStack()},
                        onSendMessage = { text, clearInput ->
                            isSending = true
                            error = ""

                            conversationController.sendMessage(
                                currentUserId = currentUserId,
                                recipientId = recipientId,
                                campsiteId = campsiteId,
                                message = text,
                                onSuccess = {
                                    isSending = false
                                    clearInput()
                                },
                                onFailure = {
                                    isSending = false
                                    error = it.message ?: "Unable to send message"
                                }
                            )
                        },
                    )
                }
            }
        }
    }

}

/**
 * Placeholder for a screen that isn't built yet.
 * @param title: name of screen that will go here.
 */
@Composable
private fun ComingSoonScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("$title — coming soon", style = MaterialTheme.typography.titleMedium)
    }
}

