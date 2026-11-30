package com.example.summit_climb.controller

import android.graphics.Bitmap
import android.net.Uri
import com.example.summit_climb.service.QRCodeService
import com.example.summit_climb.data.CampsiteRepository
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.ListingStatus
import com.example.summit_climb.service.ImageService
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObjects
import android.util.Log

/**
 * Handles the registation, validation, and editing of campsites
 * Changes the promo image, lists all the campsites belonging to an owner and provides QR codes
 *
 * @param campsiteRepository: provides access to campsite data.
 */
class OwnerCampsiteController(private val campsiteRepository: CampsiteRepository) {
    private val currentCamp = Firebase.firestore.collection("campsites")
    private val qrService = QRCodeService()
    private val imageService = ImageService()

    /**
     * Checks that a campsite's details are valid.
     *
     * @param campsite: campsite to check
     * @return a message about the error or null if the campsite is valid
     */
    fun validate(campsite: Campsite): String? {
        if (campsite.name.isBlank()) {
            return "Name is required"
        }
        if (campsite.location.isBlank()) {
            return "Location is required"
        }
        if (campsite.description.isBlank()) {
            return "Description is required"
        }
        if (campsite.maxOccupancy <= 0) {
            return "MaxOccupancy must be greater than 0"
        }
        if (campsite.price < 0) {
            return "Price cannot be negative"
        }
        if (campsite.latitude == 0.0 && campsite.longitude == 0.0) {
            return "Map location is not valid"
        }
        return null
    }

    /**
     * Saves a new campsite for the owner
     *
     * @param ownerId: ID of the owner registering the campsite
     * @param campsite: details the owner entered
     * @param imageUri: the chosen promo image
     * @param onSuccess: decides outcome upon success
     * @param onFailure: gives message upon failure
     */
    fun registerCampsite(
        ownerId: String,
        campsite: Campsite,
        imageUri: Uri?,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit,
    ) {

        val issue = validate(campsite)
        if (issue != null) {
            Log.e("RegisterCamp", "validation failed: $issue")
            onFailure(Exception(issue))
            return
        }

        val newCampsite = campsite.copy(
            id = "",
            ownerId = ownerId,
            avgRating = 0.0,
            ratings = emptyMap(),
            bookedDates = emptyList(),
            activeLotteryId = null,
            listingStatus = ListingStatus.PENDING,
            adminNotes = "",
            promoImageUrl = campsite.promoImageUrl
        )

        val document = currentCamp.document()
        document.set(newCampsite)
            .addOnSuccessListener {
                if (imageUri == null) {
                    onSuccess()
                } else {
                    addImage(document.id, imageUri, "", onSuccess) {
                        onFailure(Exception("Campsite information was saved, but the image failed to upload"))
                    }
                }
            }
            .addOnFailureListener { onFailure(Exception("Unable to save the campsite")) }
    }

    /**
     * Deletes a campsite for the owner
     *
     * @param ownerId: ID of the owner making the deletion
     * @param campsiteId: campsite that will be deleted
     * @param onSuccess: decides outcome if changes are deleted successfully
     * @param onFailure: appears on failure to delete
     * @return a message if something failed or null
     */
    fun deleteCampsite(
        ownerId: String,
        campsiteId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        currentCamp.document(campsiteId).get()
            .addOnSuccessListener { doc ->
                val promoUrl = doc.getString("promoImageUrl") ?: ""
                currentCamp.document(campsiteId).delete()
                    .addOnSuccessListener {
                        if (promoUrl.isNotBlank()) {
                            imageService.delete(promoUrl)
                        }
                        campsiteRepository.removeCampsite(campsiteId)
                        campsiteRepository.campStatusCheck(ownerId)
                        onSuccess()
                    }
                    .addOnFailureListener { onFailure(Exception("Unable to delete campsite")) }
            }
            .addOnFailureListener {
                currentCamp.document(campsiteId).delete()
                    .addOnSuccessListener {
                        campsiteRepository.removeCampsite(campsiteId)
                        campsiteRepository.campStatusCheck(ownerId)
                        onSuccess()
                    }
                    .addOnFailureListener { onFailure(Exception("Unable to delete campsite")) }
            }
    }

    /**
     * Updates campsite details for a campsite owner
     *
     * @param ownerId: ID of the owner making the changes
     * @param editCampsite: campsite with the details to change
     * @param onSuccess: decides outcome when the changes were saved
     * @param onFailure: provides a message if something failed
     */
    fun editCampsite(
        ownerId: String,
        editCampsite: Campsite,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val storedCampsite = campsiteRepository.getCampsite(editCampsite.id)
        if (storedCampsite == null) {
            onFailure(Exception("Campsite not found"))
            return
        }

        if (storedCampsite.ownerId != ownerId) {
            onFailure(Exception("Only the owner of this campsite can make changes"))
            return
        }

        val issue = validate(editCampsite)
        if (issue != null) {
            onFailure(Exception(issue))
            return
        }

        val updatedCampsite = storedCampsite.copy(
            name = editCampsite.name,
            location = editCampsite.location,
            maxOccupancy = editCampsite.maxOccupancy,
            description = editCampsite.description,
            amenities = editCampsite.amenities,
            tags = editCampsite.tags,
            price = editCampsite.price,
            rules = editCampsite.rules,
            cancellationPolicy = editCampsite.cancellationPolicy,
            latitude = editCampsite.latitude,
            longitude = editCampsite.longitude,
            availableDates = editCampsite.availableDates,
            promoImageUrl = editCampsite.promoImageUrl
        )
        currentCamp.document(editCampsite.id).set(updatedCampsite)
            .addOnSuccessListener {
                if (
                    storedCampsite.promoImageUrl.isNotBlank() &&
                    storedCampsite.promoImageUrl != updatedCampsite.promoImageUrl
                ) {
                    imageService.delete(storedCampsite.promoImageUrl)
                }
                campsiteRepository.campStatusCheck(ownerId)
                onSuccess()
            }
            .addOnFailureListener { onFailure(Exception("Unable to save changes to campsite")) }
    }

    /**
     * Replaces a campsite's promo image and deletes the old one.
     *
     * @param ownerId: ID of the owner making the change
     * @param campsiteId: campsite whose image changes
     * @param imageUri: the  image
     * @param onSuccess: decides outcome when new image is saved
     * @param onFailure: provides a message if something failed
     */
    fun changePromoImage(
        ownerId: String,
        campsiteId: String,
        imageUri: Uri,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val storedCampsite = campsiteRepository.getCampsite(campsiteId)
        if (storedCampsite == null) {
            onFailure(Exception("Campsite not found"))
            return
        }

        if (storedCampsite.ownerId != ownerId) {
            onFailure(Exception("Only the owner of this campsite can make changes"))
            return
        }

        addImage(campsiteId, imageUri, storedCampsite.promoImageUrl, onSuccess, onFailure)
    }

    /**
     * Lists the campsites that belong to an owner.
     *
     * @param ownerId: ID of the owner
     * @param onSuccess: decides the outcome when the campsite is listed
     * @param onFailure: provides a message if unable to list campsite
     * @return the owner's campsites
     */
    fun listCampsites(
        ownerId: String,
        onSuccess: (List<Campsite>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ){
        currentCamp
            .whereEqualTo("ownerId", ownerId)
            .get()
            .addOnSuccessListener { snapshot ->
            val campsiteItems = snapshot.toObjects<Campsite>()
            for (i in campsiteItems.indices)
                campsiteItems[i].id = snapshot.documents[i].id
            onSuccess(campsiteItems)
        }
            .addOnFailureListener { onFailure(Exception("Unable to list campsites")) }
    }

    /**
     * Generates the QR code for one of the owner's campsites.
     *
     * @param ownerId: ID of campsite owner
     * @param campsiteId: campsite the code points to
     * @return the QR code image or null
     */
    fun getQRCode(ownerId: String, campsiteId: String): Bitmap? {
        val storedCampsite = campsiteRepository.getCampsite(campsiteId) ?: return null
        if (storedCampsite.ownerId != ownerId) {
            return null
        }
        return qrService.generateQRCode(storedCampsite.id)
    }

    /**
     * Uploads a new image for the campsite and updates its image URL
     * in Firestore. Once the new image is successfully saved, the previous image is deleted.
     *
     * @param campsiteId campsite ID for image
     * @param imageUri The URI of the new image to upload
     * @param oldImageUrl The old URL of the previously stored image
     * @param onSuccess image is successfully uploaded and saved.
     * @param onFailure  image upload or Firestore update fails
     */
    // Helper function for changePromoImage
    private fun addImage(
        campsiteId: String,
        imageUri: Uri,
        oldImageUrl: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        imageService.upload(imageUri, "campsites/$campsiteId") { url ->
            if (url == null) {
                onFailure(Exception("Image was not able to be uploaded"))
            } else {
                currentCamp.document(campsiteId).update("promoImageUrl", url)
                    .addOnSuccessListener {
                        imageService.delete(oldImageUrl)
                        onSuccess()
                    }
                    .addOnFailureListener {
                        imageService.delete(url)
                        onFailure(Exception("Unable to save the image"))
                    }
            }
        }
    }
}