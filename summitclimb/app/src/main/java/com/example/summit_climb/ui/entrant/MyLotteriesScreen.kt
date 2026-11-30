package com.example.summit_climb.ui.entrant

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.summit_climb.ui.ScreensBackground
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.summit_climb.R

import com.example.summit_climb.ui.charcoal
import com.example.summit_climb.ui.lightGreen
import com.example.summit_climb.ui.lightRed
import com.example.summit_climb.ui.lightOrange
import com.example.summit_climb.ui.greyBlue
import com.example.summit_climb.ui.lightBlue
import com.example.summit_climb.ui.theme.screenBackground
import com.google.firebase.annotations.concurrent.Background
import androidx.navigation.NavController
import com.example.summit_climb.controller.CampsiteSearchController
import com.example.summit_climb.controller.EntrantLotteryController
import com.example.summit_climb.ui.Routes
import com.example.summit_climb.model.Lottery
import com.example.summit_climb.model.WaitlistEntry
import com.example.summit_climb.model.WaitlistResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Purpose: the entrant's "My Lotteries" tab.
 * A scrollable list of every lottery the entrant is in, with a status badge on each.
 * Pending -> Leave Lottery (asks "are you sure?" first)
 * Won -> Confirm Reservation (opens the reservation screen)
 * Lost -> no button
 * Leaving, declining or reserving removes the lottery from the list (reserved ones show in My Reservations).
 * After leaving, a short message shows at the top and disappears by itself.
 * Opened from the bottom bar's Lotteries button and from lottery notifications.
 * [MyLotteriesScreen] gets the entrant's lotteries from [EntrantLotteryController] and leaves through it.
 */

/**
 * My Lotteries screen.
 * load the entrant's waitlist entries then turn each entry into a card(Pending, Won or Lost).
 * Confirm Reservation opens reservation screen.
 *
 * @param navController: used by Confirm Reservation.
 * @param lotteryController: loads  entrant's lotteries and leaves them.
 * @param searchController: gives each card its campsite's name and location.
 */
@Composable
fun MyLotteriesScreen(
    navController: NavController,
    lotteryController: EntrantLotteryController,
    searchController: CampsiteSearchController
) {
    // the entrant's waitlist entries from Firestore
    var myEntries by remember { mutableStateOf<List<WaitlistEntry>>(emptyList()) }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        lotteryController.getMyLotteries { entries -> myEntries = entries }
    }

    // one card per entry that is still Pending, Won or Lost.
    val lotteries = myLotteryCards(myEntries, lotteryController, searchController)

    MyLotteriesContent(
        lotteries = lotteries,
        message = message,
        onMessageShown = { message = "" },
        onLeave = { lotteryId ->
            // Step 3: leave
            val lottery = lotteryController.getLottery(lotteryId)
            val entry = myEntries.find { it.lotteryId == lotteryId }
            val campsiteName = lotteries.find { it.lotteryId == lotteryId }?.campsiteName ?: ""

            if (lottery != null && entry != null) {
                lotteryController.leaveLottery(lottery, entry) { problem ->
                    if (problem == null) {
                        myEntries = myEntries.filter { it.lotteryId != lotteryId }
                        message = MyLotteriesText.left(campsiteName)
                    } else {
                        message = problem
                    }
                }
            }
        },
        onConfirmReservation = { lotteryId ->
            navController.navigate(Routes.reservation(lotteryId))
        }
    )
}

/**
 * Builds cards for entrant's entries.
 * Entries whose lottery isn't loaded (or was deleted) are skipped and so are
 * DECLINED and RESERVED entries (see [lotteryCardFor]).
 *
 * @param myEntries: entrant's waitlist entries.
 * @param lotteryController: finds each entry's lottery.
 * @param searchController: finds each lottery's campsite.
 * @return cards to show.
 */
fun myLotteryCards(
    myEntries: List<WaitlistEntry>,
    lotteryController: EntrantLotteryController,
    searchController: CampsiteSearchController
): List<LotteryUiItem> {
    val cards = mutableListOf<LotteryUiItem>()

    for (entry in myEntries) {
        val lottery = lotteryController.getLottery(entry.lotteryId) ?: continue

        val campsiteId = lottery.campsiteIds.firstOrNull()
        val campsite = if (campsiteId == null) null else searchController.campsiteDetails(campsiteId)

        val card = lotteryCardFor(
            entry = entry,
            lottery = lottery,
            campsiteName = campsite?.name ?: "Unknown campsite",
            location = campsite?.location ?: ""
        )
        if (card != null) {
            cards.add(card)
        }
    }
    return cards
}



/**
 * What one lottery card shows.
 *
 * @property lotteryId: which lottery this card is for.
 * @property campsiteName: name at the top of the card.
 * @property location: city/area under the name.
 * @property status: "Pending", "Won" or "Lost".
 * @property info: line under the location, e.g. "Lottery closes October 30, 2026".
 */
data class LotteryUiItem(
    val lotteryId: String,
    val campsiteName: String,
    val location: String,
    val status: String,
    val info: String
)

/**
 * The layout of the My Lotteries screen.
 *
 * @param lotteries: the entrant's lotteries to show.
 * @param message: short message shown at the top (e.g. after leaving). Empty shows nothing.
 * @param onMessageShown: called after the message has shown for 3 seconds, so it can be cleared.
 * @param onLeave: called with a lotteryId after the entrant confirms leaving.
 * @param onConfirmReservation: called with a lotteryId when the entrant taps Confirm Reservation.
 */
@Composable
fun MyLotteriesContent(
    lotteries: List<LotteryUiItem>,
    message: String,
    onMessageShown: () -> Unit,
    onLeave: (String) -> Unit,
    onConfirmReservation: (String) -> Unit
) {
    // the lottery waiting for the user to confirm leaving (null = no popup)
    var toLeave by remember { mutableStateOf<LotteryUiItem?>(null) }

    // hide the message after 3 seconds
    LaunchedEffect(message) {
        if (message.isNotEmpty()) {
            delay(3000)
            onMessageShown()
        }
    }

    Box(Modifier
        .fillMaxSize()
        .background(screenBackground)
    ) {
        Image(
            painter = painterResource(R.drawable.mountain_header),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp) )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {

            Spacer(modifier = Modifier.height(55.dp))
            //title
            Text(
                text = MyLotteriesText.TITLE,
                fontSize    = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = Color(0xFF2C4352),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            //short message (after leaving)
            if (message.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    color = charcoal,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(greyBlue, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .testTag(MyLotteriesTags.MESSAGE)
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            if (lotteries.isEmpty()) {
                Text(text = MyLotteriesText.NONE, color = charcoal, fontSize = 14.sp)
            }

            //scrollable list of lottery cards
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(lotteries) { lottery ->
                    LotteryCard(
                        lottery = lottery,
                        onLeave = { toLeave = lottery },     // opens the popup first
                        onConfirmReservation = onConfirmReservation
                    )
                }
            }
        }

        //"Leave Lottery?" popup
        val leaving = toLeave
        if (leaving != null) {
            AlertDialog(
                onDismissRequest = { toLeave = null },
                title = { Text(MyLotteriesText.LEAVE_TITLE) },
                text = { Text("Are you sure you would like to leave the lottery for ${leaving.campsiteName}?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onLeave(leaving.lotteryId)
                            toLeave = null
                        },
                        modifier = Modifier.testTag(MyLotteriesTags.CONFIRM_LEAVE)
                    ) {
                        Text(MyLotteriesText.CONFIRM_LEAVE, color = lightRed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { toLeave = null }) {
                        Text(MyLotteriesText.CANCEL, color = charcoal)
                    }
                }
            )
        }
    }
}

/**
 * Displays a lottery card with its status and available actions.
 *
 * @param lottery: lottery information to display.
 * @param onLeave: called when the entrant taps Leave Lottery.
 * @param onConfirmReservation: called with the lottery ID when confirming a reservation.
 */
@Composable
fun LotteryCard(
    lottery: LotteryUiItem,
    onLeave: () -> Unit,
    onConfirmReservation: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color.White,
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        //name on the left, status badge on the right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = lottery.campsiteName,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                color = Color(0xFF2C4352)
            )
            Text(
                text = lottery.status,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                modifier = Modifier
                    .background(statusColor(lottery.status), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Text(text = lottery.location, fontSize = 14.sp, color = charcoal)
        Text(text = lottery.info, fontSize = 13.sp, color = charcoal)

        //Pending: Leave Lottery
        if (lottery.status == MyLotteriesText.PENDING) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = lightBlue)
            Button(
                onClick = onLeave,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(MyLotteriesTags.leave(lottery.lotteryId)),
                colors = ButtonDefaults.buttonColors(containerColor = greyBlue)
            ) {
                Text(text = MyLotteriesText.LEAVE, color = Color(0xFF2C4352))
            }
        }

        //Won: Confirm Reservation
        if (lottery.status == MyLotteriesText.WON) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = lightBlue)
            Button(
                onClick = { onConfirmReservation(lottery.lotteryId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(MyLotteriesTags.confirm(lottery.lotteryId)),
                colors = ButtonDefaults.buttonColors(containerColor = greyBlue)
            ) {
                Text(text = MyLotteriesText.CONFIRM_RESERVATION, color = Color(0xFF2C4352))
            }
        }
    }
}

private val cardDateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.CANADA)

/**
 * Builds one card from the entrant's entry and its lottery.
 * WAITING -> Pending, WON -> Won, LOST -> Lost.
 * DECLINED and RESERVED aren't shown, so this returns null for them since reserved ones show in My Reservations.
 *
 * @param entry: the entrant's entry in the lottery.
 * @param lottery: the lottery the entry belongs to.
 * @param campsiteName: name to show at the top of the card.
 * @param location: city/area under the name.
 * @return the card, or null if it shouldn't be shown.
 */
fun lotteryCardFor(entry: WaitlistEntry, lottery: Lottery, campsiteName: String, location: String): LotteryUiItem? {
    if (entry.result == WaitlistResult.WAITING) {
        val closes = cardDateFormat.format(Date(lottery.registrationEnd))
        return LotteryUiItem(lottery.id, campsiteName, location, MyLotteriesText.PENDING, MyLotteriesText.closes(closes))
    }
    if (entry.result == WaitlistResult.WON) {
        val start = cardDateFormat.format(Date(lottery.bookingStart))
        val end = cardDateFormat.format(Date(lottery.bookingEnd))
        return LotteryUiItem(lottery.id, campsiteName, location, MyLotteriesText.WON, MyLotteriesText.reserveBetween(start, end))
    }
    if (entry.result == WaitlistResult.LOST) {
        return LotteryUiItem(lottery.id, campsiteName, location, MyLotteriesText.LOST, MyLotteriesText.NOT_SELECTED)
    }
    return null
}

/**
 * Gets the background colour of the lottery status badge.
 *
 * @param status: current lottery status.
 * @return the colour associated with the status.
 */
fun statusColor(status: String): Color {
    if (status == MyLotteriesText.PENDING) return lightOrange
    if (status == MyLotteriesText.WON) return lightGreen
    return lightRed   // Lost
}

// Text shown on the My Lotteries screen. Tests compare against these.
object MyLotteriesText {
    const val TITLE = "My Lotteries"
    const val PENDING = "Pending"
    const val WON = "Won"
    const val LOST = "Lost"
    const val LEAVE = "Leave Lottery"
    const val CONFIRM_RESERVATION = "Confirm Reservation"
    const val NONE = "You haven't joined any lotteries yet."
    const val LEAVE_TITLE = "Leave Lottery?"
    const val CONFIRM_LEAVE = "Yes, leave lottery"
    const val CANCEL = "Cancel"

    /**
     * Creates the message shown after leaving a lottery.
     *
     * @param campsiteName: name of the campsite.
     * @return the confirmation message.
     */
    fun left(campsiteName: String): String {
        return "You left the lottery for $campsiteName."
    }

    const val NOT_SELECTED = "You weren't selected this time."

    /**
     * Creates the registration closing message.
     *
     * @param date: registration closing date.
     * @return the formatted message.
     */
    fun closes(date: String): String {
        return "Lottery closes $date"
    }

    /**
     * Creates the booking period message for a winning entrant.
     *
     * @param start: booking period start date.
     * @param end: booking period end date.
     * @return the formatted booking period message.
     */
    fun reserveBetween(start: String, end: String): String {
        return "You've been selected! Reserve between $start and $end."
    }
}

object MyLotteriesTags {
    const val MESSAGE = "lotteriesMessage"
    const val CONFIRM_LEAVE = "confirmLeaveButton"

    /**
     * @param lotteryId: ID of the lottery.
     * @return the test tag for the Leave Lottery button.
     */
    fun leave(lotteryId: String): String {
        return "leave_$lotteryId"
    }

    /**
     * @param lotteryId: ID of the lottery.
     * @return the test tag for the Confirm Reservation button.
     */
    fun confirm(lotteryId: String): String {
        return "confirm_$lotteryId"
    }
}

/** Displays the My Lotteries screen using sample data. */
@Preview(showBackground = true)
@Composable
fun MyLotteriesPreview() {
    var lotteries by remember {
        mutableStateOf(
            listOf(
                LotteryUiItem("1", "Summit Camp", "Banff, AB", "Pending", "Lottery closes October 30, 2026"),
                LotteryUiItem("2", "Cedar Valley", "Banff, AB", "Won", "You've been selected!"),
                LotteryUiItem("4", "Pine Ridge", "Canmore, AB", "Lost", "You weren't selected this time.")
            )
        )
    }
    var message by remember { mutableStateOf("") }

    MyLotteriesContent(
        lotteries = lotteries,
        message = message,
        onMessageShown = { message = "" },
        onLeave = { id ->
            val name = lotteries.find { it.lotteryId == id }?.campsiteName ?: ""
            lotteries = lotteries.filter { it.lotteryId != id }
            message = MyLotteriesText.left(name)
        },
        onConfirmReservation = {}
    )
}