package com.example.summit_climb.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.example.summit_climb.controller.AdminController
import com.example.summit_climb.controller.AdminFlagging
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.ListingStatus
import com.example.summit_climb.ui.ConfirmDialog
import com.example.summit_climb.ui.charcoal
import com.example.summit_climb.ui.darkGreen
import com.example.summit_climb.ui.greyBlue
import com.example.summit_climb.ui.lightBlue
import com.example.summit_climb.ui.lightGreen
import com.example.summit_climb.ui.lightOrange
import com.example.summit_climb.ui.lightRed
import com.example.summit_climb.ui.noLotteryGrey
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

/**
 * Purpose: admin's Manage Campsites screen
 *
 * Browse every campsite, whatever its listing status and search by name, keyword or location.
 * Filter by status (Pending, Approved, Deactivated, Rejected) and show only flagged campsites.
 * See why a campsite was flagged by [AdminFlagging] (no image, location, price or dates).
 * Tap card to open its actions:
 * Approve/Reactivate, Deactivate(hide from entrants), Remove(delete for good),
 * Flag/Remove flag.
 * Remove review
 */

/**
 * One review shown on campsite card.
 *
 * @property reservationId: reservation the review was written for.
 * @property stars: star rating
 * @property text: Written review, empty if there is none, or it was removed.
 */
data class AdminReviewItem(
    val reservationId: String,
    val stars: Int,
    val text: String
)

/**
 * Reads campsites from [controller] and runs admin's actions through it.
 *
 * @param navController: used by the back button.
 * @param controller: the admin controller that loads and changes campsites.
 */
@Composable
fun AdminCampsitesScreen(
    navController: NavController,
    controller: AdminController
) {
    // short message shown at top after an action
    var message by remember { mutableStateOf("") }

    // Shows the right message after an action finishes.
    fun report(saved: Boolean, successMessage: String) {
        message = if (saved) {
            successMessage
        } else {
            AdminCampsitesText.FAILED
        }
    }

    // A Compose state list, so screen redraws when Firestore changes.
    val campsites = controller.allCampsites()

    AdminCampsitesContent(
        campsites = campsites,
        message = message,
        onMessageShown = { message = "" },
        onBack = { navController.popBackStack() },
        onApprove = { campsite ->
            controller.approveCampsite(campsite) { saved ->
                report(saved, AdminCampsitesText.approved(campsite.name))
            }
        },
        onDeactivate = { campsite ->
            controller.deactivateCampsite(campsite) { saved ->
                report(saved, AdminCampsitesText.deactivated(campsite.name))
            }
        },
        onRemove = { campsite ->
            controller.removeCampsite(campsite) { saved ->
                report(saved, AdminCampsitesText.removed(campsite.name))
            }
        },
        onFlagChange = { campsite, flagged ->
            controller.setCampsiteFlagged(campsite, flagged) {
                message = AdminCampsitesText.FAILED
            }
        },
        onRemoveReview = { campsite, reservationId, removeStars ->
            controller.removeReview(campsite.id, reservationId, removeStars) { saved ->
                report(saved, AdminCampsitesText.REVIEW_REMOVED)
            }
        }
    )
}

/**
 * The layout of screen.
 *
 * @param campsites: campsites to show.
 * @param message: short message shown at top after an action.
 * @param onMessageShown: called after  message has shown for 3 seconds, so it can be cleared.
 * @param onBack: called when admin taps "Back".
 * @param onApprove: called with a campsite when admin taps Approve or Reactivate.
 * @param onDeactivate: called with a campsite when admin taps Deactivate.
 * @param onRemove: called with a campsite after admin confirms removing it.
 * @param onFlagChange: called with a campsite and its new flagged state.
 * @param onRemoveReview: called with campsite, reservation ID and `removeStars` after admin confirms removing a review.
 */
@Composable
fun AdminCampsitesContent(
    campsites: List<Campsite>,
    message: String = "",
    onMessageShown: () -> Unit = {},
    onBack: () -> Unit = {},
    onApprove: (Campsite) -> Unit = {},
    onDeactivate: (Campsite) -> Unit = {},
    onRemove: (Campsite) -> Unit = {},
    onFlagChange: (Campsite, Boolean) -> Unit = { _, _ -> },
    onRemoveReview: (Campsite, String, Boolean) -> Unit = { _, _, _ -> }
) {
    // search and filter choices
    var searchText by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ListingStatus?>(null) }
    var flaggedOnly by remember { mutableStateOf(false) }

    // the card that is open (shows its actions and reviews)
    var openCampsiteId by remember { mutableStateOf<String?>(null) }

    // waiting for "Are you sure?"
    var campsiteToRemove by remember { mutableStateOf<Campsite?>(null) }
    var reviewToRemove by remember { mutableStateOf<PendingReviewRemoval?>(null) }

    // hide message after 3 seconds
    LaunchedEffect(message) {
        if (message.isNotEmpty()) {
            delay(3.seconds)
            onMessageShown()
        }
    }

    val visible = AdminController.filterCampsites(
        campsites = campsites,
        searchText = searchText,
        status = statusFilter,
        flaggedOnly = flaggedOnly
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 16.dp)
    ) {
        // title and back
        Text(
            text = AdminCampsitesText.TITLE,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            textAlign = TextAlign.Center,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = charcoal
        )

        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag(AdminCampsitesTags.BACK)
        ) {
            Text(text = AdminCampsitesText.BACK, color = Color.Black)
        }

        // search box
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = { Text(AdminCampsitesText.SEARCH_HINT, color = Color.Gray) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray)
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color.Black,
                unfocusedBorderColor = Color.Black
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(AdminCampsitesTags.SEARCH_BOX)
        )

        Spacer(Modifier.height(12.dp))

        // status filter and Flagged toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            StatusDropdown(
                selected = statusFilter,
                onSelect = { status -> statusFilter = status }
            )

            FilterPill(
                text = AdminCampsitesText.FLAGGED,
                selected = flaggedOnly,
                onClick = { flaggedOnly = !flaggedOnly },
                modifier = Modifier.testTag(AdminCampsitesTags.FLAGGED_FILTER)
            )
        }

        // message after an action
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                color = charcoal,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(greyBlue, RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .testTag(AdminCampsitesTags.MESSAGE)
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = AdminCampsitesText.count(visible.size),
            fontSize = 11.sp,
            color = charcoal,
            modifier = Modifier.padding(start = 4.dp)
        )

        Spacer(Modifier.height(8.dp))

        if (visible.isEmpty()) {
            Text(AdminCampsitesText.NONE, color = charcoal, fontSize = 14.sp)
        }

        // campsite cards
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(visible, key = { it.id }) { campsite ->
                val isOpen = openCampsiteId == campsite.id

                AdminCampsiteCard(
                    campsite = campsite,
                    isOpen = isOpen,
                    onCardClick = {
                        // tapping an open card closes it
                        openCampsiteId = if (isOpen) null else campsite.id
                    },
                    onApprove = { onApprove(campsite) },
                    onDeactivate = { onDeactivate(campsite) },
                    onRemoveClick = { campsiteToRemove = campsite },
                    onFlagClick = { onFlagChange(campsite, !campsite.flagged) },
                    onRemoveReviewClick = { reservationId, removeStars ->
                        reviewToRemove = PendingReviewRemoval(campsite, reservationId, removeStars)
                    }
                )
            }
        }
    }

    // Remove campsite? popup
    val removing = campsiteToRemove
    if (removing != null) {
        ConfirmDialog(
            title = AdminCampsitesText.REMOVE_TITLE,
            message = AdminCampsitesText.removeMessage(removing.name),
            confirmText = AdminCampsitesText.REMOVE,
            onConfirm = {
                onRemove(removing)
                campsiteToRemove = null
                openCampsiteId = null
            },
            onDismiss = { campsiteToRemove = null }
        )
    }

    // Remove review? popup
    val pendingReview = reviewToRemove
    if (pendingReview != null) {
        val reviewMessage = if (pendingReview.removeStars) {
            AdminCampsitesText.REMOVE_RATING_MESSAGE
        } else {
            AdminCampsitesText.REMOVE_REVIEW_MESSAGE
        }

        ConfirmDialog(
            title = AdminCampsitesText.REMOVE_REVIEW_TITLE,
            message = reviewMessage,
            confirmText = AdminCampsitesText.REMOVE,
            onConfirm = {
                onRemoveReview(
                    pendingReview.campsite,
                    pendingReview.reservationId,
                    pendingReview.removeStars
                )
                reviewToRemove = null
            },
            onDismiss = { reviewToRemove = null }
        )
    }
}

/**
 * A review the admin asked to remove, waiting for "Are you sure?".
 */
private data class PendingReviewRemoval(
    val campsite: Campsite,
    val reservationId: String,
    val removeStars: Boolean
)

/**
 * One campsite card.
 * When open, it also shows admin actions and reviews.
 *
 * @param campsite: campsite to show.
 * @param isOpen: `true` to show actions and reviews.
 * @param onCardClick: called when admin taps the card.
 * @param onApprove: called when admin taps Approve or Reactivate.
 * @param onDeactivate: called when admin taps Deactivate.
 * @param onRemoveClick: called when admin taps Remove (the popup comes next).
 * @param onFlagClick: called when admin taps Flag or Remove flag.
 * @param onRemoveReviewClick: called with reservation ID and `removeStars`.
 */
@Composable
private fun AdminCampsiteCard(
    campsite: Campsite,
    isOpen: Boolean,
    onCardClick: () -> Unit,
    onApprove: () -> Unit,
    onDeactivate: () -> Unit,
    onRemoveClick: () -> Unit,
    onFlagClick: () -> Unit,
    onRemoveReviewClick: (String, Boolean) -> Unit
) {
    val flagReasons = AdminFlagging.campsiteFlagReasons(campsite)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag(AdminCampsitesTags.card(campsite.id)),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = noLotteryGrey)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // summary row
            Row(verticalAlignment = Alignment.CenterVertically) {
                CampsiteThumbnail(imageUrl = campsite.promoImageUrl)

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = campsite.name.ifBlank { AdminCampsitesText.UNNAMED },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = charcoal
                    )
                    Text(
                        text = campsite.location.ifBlank { AdminFlagging.NO_LOCATION },
                        fontSize = 14.sp,
                        color = charcoal
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(status = campsite.listingStatus)

                        if (campsite.flagged) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = AdminCampsitesText.FLAGGED,
                                tint = Color.Red,
                                modifier = Modifier
                                    .size(16.dp)
                                    .testTag(AdminCampsitesTags.flagIcon(campsite.id))
                            )
                        }
                    }
                }

                Text(
                    text = formatAdminRating(campsite),
                    fontSize = 13.sp,
                    color = charcoal
                )
            }

            // why it is flagged
            if (campsite.flagged) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = flagReasonText(flagReasons),
                    fontSize = 13.sp,
                    color = Color.Red,
                    modifier = Modifier.testTag(AdminCampsitesTags.flagReasons(campsite.id))
                )
            }

            //  actions and reviews (only when open)
            if (isOpen) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = lightBlue)

                CampsiteActions(
                    campsite = campsite,
                    onApprove = onApprove,
                    onDeactivate = onDeactivate,
                    onRemoveClick = onRemoveClick,
                    onFlagClick = onFlagClick
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = lightBlue)

                ReviewsList(
                    campsite = campsite,
                    onRemoveReviewClick = onRemoveReviewClick
                )
            }
        }
    }
}

/**
 * The admin's buttons for one campsite.
 * Approve shows unless the campsite is already approved (it says "Reactivate" for a hidden one).
 * Deactivate shows unless the campsite is already hidden.
 */
@Composable
private fun CampsiteActions(
    campsite: Campsite,
    onApprove: () -> Unit,
    onDeactivate: () -> Unit,
    onRemoveClick: () -> Unit,
    onFlagClick: () -> Unit
) {
    val status = campsite.listingStatus

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (status != ListingStatus.APPROVED) {
            val approveLabel = if (status == ListingStatus.HIDDEN) {
                AdminCampsitesText.REACTIVATE
            } else {
                AdminCampsitesText.APPROVE
            }
            FilterPill(
                text = approveLabel,
                selected = false,
                onClick = onApprove,
                modifier = Modifier.testTag(AdminCampsitesTags.approve(campsite.id))
            )
        }

        if (status != ListingStatus.HIDDEN) {
            FilterPill(
                text = AdminCampsitesText.DEACTIVATE,
                selected = false,
                onClick = onDeactivate,
                modifier = Modifier.testTag(AdminCampsitesTags.deactivate(campsite.id))
            )
        }
    }

    Spacer(Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val flagLabel = if (campsite.flagged) {
            AdminCampsitesText.REMOVE_FLAG
        } else {
            AdminCampsitesText.FLAG
        }
        FilterPill(
            text = flagLabel,
            selected = false,
            onClick = onFlagClick,
            modifier = Modifier.testTag(AdminCampsitesTags.flag(campsite.id))
        )

        // Remove is red as it is permanent action
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(lightRed)
                .clickable { onRemoveClick() }
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag(AdminCampsitesTags.remove(campsite.id))
        ) {
            Text(AdminCampsitesText.REMOVE, color = Color.White, fontSize = 14.sp)
        }
    }
}

/**
 * Every review on a campsite, each with "Remove review" and "Remove rating".
 * "Remove review" only shows when there is written text to remove.
 */
@Composable
private fun ReviewsList(
    campsite: Campsite,
    onRemoveReviewClick: (String, Boolean) -> Unit
) {
    val reviews = adminReviewItems(campsite)

    Text(
        text = AdminCampsitesText.REVIEWS,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = charcoal
    )

    if (reviews.isEmpty()) {
        Text(AdminCampsitesText.NO_REVIEWS, fontSize = 13.sp, color = charcoal)
        return
    }

    for (review in reviews) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            // stars
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(review.stars) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFB547),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "${review.stars}/5",
                    fontSize = 12.sp,
                    color = charcoal,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            // written review
            Text(
                text = review.text.ifBlank { AdminCampsitesText.NO_TEXT },
                fontSize = 13.sp,
                color = charcoal,
                modifier = Modifier.padding(top = 4.dp)
            )

            // remove buttons
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (review.text.isNotBlank()) {
                    TextButton(
                        onClick = { onRemoveReviewClick(review.reservationId, false) },
                        modifier = Modifier.testTag(AdminCampsitesTags.removeReview(review.reservationId))
                    ) {
                        Text(AdminCampsitesText.REMOVE_REVIEW, color = Color.Red, fontSize = 13.sp)
                    }
                }
                TextButton(
                    onClick = { onRemoveReviewClick(review.reservationId, true) },
                    modifier = Modifier.testTag(AdminCampsitesTags.removeRating(review.reservationId))
                ) {
                    Text(AdminCampsitesText.REMOVE_RATING, color = Color.Red, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * The campsite's promo image or a mountain icon if it has none.
 * @param imageUrl: download URL of image and empty string for no image.
 */
@Composable
private fun CampsiteThumbnail(imageUrl: String) {
    val shape = RoundedCornerShape(16.dp)
    if (imageUrl.isBlank()) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(shape)
                .background(greyBlue),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Landscape,
                contentDescription = AdminFlagging.NO_IMAGE,
                tint = charcoal
            )
        }
    } else {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(shape)
        )
    }
}

/**
 * A small rounded badge with listing status
 * @param status: campsite's listing status.
 */
@Composable
private fun StatusBadge(status: ListingStatus) {
    val background = when (status) {
        ListingStatus.APPROVED -> lightGreen
        ListingStatus.PENDING -> lightOrange
        ListingStatus.HIDDEN -> lightRed
        ListingStatus.REJECTED -> lightRed
    }
    val textColor = if (status == ListingStatus.APPROVED) darkGreen else Color.White

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 3.dp)
    ) {
        Text(
            text = statusLabel(status),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

/**
 * A rounded box button. A selected button is drawn in a darker blue.
 */
@Composable
private fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background = if (selected) lightBlue else greyBlue

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(text = text, color = charcoal, fontSize = 14.sp)
    }
}

/**
 * The "Status" button. Tapping it opens a menu: All, Pending, Approved, Deactivated, Rejected.
 *
 * @param selected: the status being shown, or `null` for all.
 * @param onSelect: called with the chosen status, or `null` for All.
 */
@Composable
private fun StatusDropdown(
    selected: ListingStatus?,
    onSelect: (ListingStatus?) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    val label = if (selected == null) {
        AdminCampsitesText.STATUS
    } else {
        statusLabel(selected)
    }

    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(greyBlue)
                .clickable { menuOpen = true }
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag(AdminCampsitesTags.STATUS_FILTER),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = charcoal, fontSize = 14.sp)
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = charcoal,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(AdminCampsitesText.ALL) },
                onClick = {
                    menuOpen = false
                    onSelect(null)
                }
            )
            for (status in ListingStatus.entries) {
                DropdownMenuItem(
                    text = { Text(statusLabel(status)) },
                    onClick = {
                        menuOpen = false
                        onSelect(status)
                    }
                )
            }
        }
    }
}

// small helpers

/**
 * word shown for a listing status. HIDDEN is "Deactivated"
 * @param status:  listing status.
 * @return  "Pending" or "Deactivated".
 */
fun statusLabel(status: ListingStatus): String {
    return when (status) {
        ListingStatus.PENDING -> AdminCampsitesText.PENDING
        ListingStatus.APPROVED -> AdminCampsitesText.APPROVED
        ListingStatus.HIDDEN -> AdminCampsitesText.DEACTIVATED
        ListingStatus.REJECTED -> AdminCampsitesText.REJECTED
    }
}

/**
 * Lists a campsite's reviews for admin, one per reservation that has stars or text.
 *
 * @param campsite: campsite whose reviews to list.
 * @return reviews, sorted by reservation ID
 */
fun adminReviewItems(campsite: Campsite): List<AdminReviewItem> {
    val reservationIds = (campsite.ratings.keys + campsite.reviews.keys).sorted()

    val items = mutableListOf<AdminReviewItem>()
    for (reservationId in reservationIds) {
        val stars = campsite.ratings[reservationId] ?: 0
        val text = campsite.reviews[reservationId] ?: ""
        items.add(AdminReviewItem(reservationId, stars, text))
    }
    return items
}

/**
 * The red flagged campsite.
 * @param reasons: from [AdminFlagging.campsiteFlagReasons].
 * @return "Flagged: reason"
 */
fun flagReasonText(reasons: List<String>): String {
    if (reasons.isEmpty()) {
        return AdminCampsitesText.FLAGGED_NOTHING_MISSING
    }
    return "Flagged: " + reasons.joinToString(", ")
}


/**
 * The campsite's average rating for the card.
 *
 * @param campsite: campsite whose average rating is displayed.
 * @return "4.5 ★" or "No ratings" if nobody rated it.
 */
fun formatAdminRating(campsite: Campsite): String {
    if (campsite.ratings.isEmpty()) {
        return AdminCampsitesText.NO_RATINGS
    }
    val rounded = String.format(Locale.US, "%.1f", campsite.avgRating)
    return "$rounded ★"
}

/** Text shown on [AdminCampsitesScreen]. for tests */
object AdminCampsitesText {
    const val TITLE = "Manage Campsites"
    const val BACK = "← Back"
    const val SEARCH_HINT = "Search by name, keyword or location"
    const val STATUS = "Status"
    const val ALL = "All"
    const val FLAGGED = "Flagged"
    const val NONE = "No campsites match."
    const val UNNAMED = "Unnamed campsite"

    // status words
    const val PENDING = "Pending"
    const val APPROVED = "Approved"
    const val DEACTIVATED = "Deactivated"
    const val REJECTED = "Rejected"

    // actions
    const val APPROVE = "Approve"
    const val REACTIVATE = "Reactivate"
    const val DEACTIVATE = "Deactivate"
    const val REMOVE = "Remove"
    const val FLAG = "Flag"
    const val REMOVE_FLAG = "Remove flag"

    // reviews
    const val REVIEWS = "Reviews"
    const val NO_REVIEWS = "No reviews yet."
    const val NO_TEXT = "(no written review)"
    const val NO_RATINGS = "No ratings"
    const val REMOVE_REVIEW = "Remove review"
    const val REMOVE_RATING = "Remove rating"

    // popups
    const val REMOVE_TITLE = "Remove campsite?"
    const val REMOVE_REVIEW_TITLE = "Remove review?"
    const val REMOVE_REVIEW_MESSAGE =
        "The written review will be removed. The star rating stays."
    const val REMOVE_RATING_MESSAGE =
        "The star rating and written review will both be removed, and the average rating will be recalculated."

    // messages after an action
    const val FAILED = "Something went wrong. Please try again."
    const val REVIEW_REMOVED = "Review removed."
    const val FLAGGED_NOTHING_MISSING = "Flagged: nothing is missing now. Check it and remove the flag."

    /**
     * Formats the number of campsites.
     *
     * @param size: number of campsites.
     * @return the formatted campsite count.
     */
    fun count(size: Int): String {
        return if (size == 1) "1 campsite" else "$size campsites"
    }

    /**
     * Creates the campsite removal confirmation message.
     *
     * @param campsiteName: name of the campsite.
     * @return the confirmation message.
     */
    fun removeMessage(campsiteName: String): String {
        return "$campsiteName will be deleted for good, with its image. This can't be undone."
    }

    /**
     * @param campsiteName: name of the approved campsite.
     * @return the approval message.
     */
    fun approved(campsiteName: String): String {
        return "$campsiteName approved."
    }
    /**
     * @param campsiteName: name of the deactivated campsite.
     * @return the deactivation message.
     */
    fun deactivated(campsiteName: String): String {
        return "$campsiteName deactivated. Entrants can't see it now."
    }
    /**
     * @param campsiteName: name of the removed campsite.
     * @return the removal message.
     */
    fun removed(campsiteName: String): String {
        return "$campsiteName removed."
    }
}

/** Test tags on [AdminCampsitesScreen] for UI tests. */
object AdminCampsitesTags {
    const val BACK = "adminCampsitesBack"
    const val SEARCH_BOX = "adminCampsitesSearch"
    const val STATUS_FILTER = "adminCampsitesStatusFilter"
    const val FLAGGED_FILTER = "adminCampsitesFlaggedFilter"
    const val MESSAGE = "adminCampsitesMessage"

    fun card(campsiteId: String) = "adminCampsiteCard_$campsiteId"
    fun flagIcon(campsiteId: String) = "adminCampsiteFlagIcon_$campsiteId"
    fun flagReasons(campsiteId: String) = "adminCampsiteFlagReasons_$campsiteId"
    fun approve(campsiteId: String) = "adminCampsiteApprove_$campsiteId"
    fun deactivate(campsiteId: String) = "adminCampsiteDeactivate_$campsiteId"
    fun remove(campsiteId: String) = "adminCampsiteRemove_$campsiteId"
    fun flag(campsiteId: String) = "adminCampsiteFlag_$campsiteId"
    fun removeReview(reservationId: String) = "adminRemoveReview_$reservationId"
    fun removeRating(reservationId: String) = "adminRemoveRating_$reservationId"
}
