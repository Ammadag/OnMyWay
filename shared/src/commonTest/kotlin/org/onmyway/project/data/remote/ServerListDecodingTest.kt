package org.onmyway.project.data.remote

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Rows exactly as the Supabase functions return them (captured from the local test database, migration 11).
 * Guards against DTO field names drifting from the server contract — a wrong name makes the whole list fail.
 */
class ServerListDecodingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun my_chat_rooms_row() {
        val row = """{"room_id":"5b8cbb64-8488-4314-a7a0-6ac803ff6253","post_id":"aaaaaaaa-0000-0000-0000-000000000003","other_user_id":"11111111-1111-1111-1111-111111111111","other_display_name":"Hamza R.","other_avatar_url":null,"other_verified":true,"pickup_title":"Soan Garden","dropoff_title":"Blue Area","last_message_body":"Which gate exactly?","last_message_sender_id":"11111111-1111-1111-1111-111111111111","last_message_at":"2026-12-06T11:11:24.731697+05:00","my_last_read_at":"2026-12-06T11:11:24.739046+05:00","unread_count":0,"created_at":"2026-12-06T11:11:24.729281+05:00"}"""
        val dto = json.decodeFromString<ChatRoomDto>(row)
        assertEquals("5b8cbb64-8488-4314-a7a0-6ac803ff6253", dto.id)
        assertEquals("Hamza R.", dto.otherDisplayName)
        assertEquals("Which gate exactly?", dto.lastMessageBody)
    }

    @Test
    fun chat_message_row() {
        val row = """{"id":"cccccccc-0000-0000-0000-000000000001","room_id":"292167f3-0fd6-4998-bb9f-87fcc47febfb","sender_id":"22222222-2222-2222-2222-222222222222","body":"Salam! I will be at the gate by 8.","created_at":"2026-12-06T11:11:24.67991+05:00"}"""
        val dto = json.decodeFromString<ChatMessageDto>(row)
        assertEquals("292167f3-0fd6-4998-bb9f-87fcc47febfb", dto.roomId)
    }

    @Test
    fun my_seat_requests_row() {
        val row = """{"id":"cccccccc-0000-0000-0000-000000000001","post_id":"aaaaaaaa-0000-0000-0000-000000000003","requester_id":"22222222-2222-2222-2222-222222222222","host_id":"11111111-1111-1111-1111-111111111111","seats":1,"message":"Near the main gate","status":"approved","created_at":"2026-12-06T11:11:24.724158+05:00","updated_at":"2026-12-06T11:11:24.742395+05:00","is_incoming":false,"other_user_id":"11111111-1111-1111-1111-111111111111","other_display_name":"Hamza R.","other_avatar_url":null,"other_verified":true,"post_type":"ride_offer","pickup_title":"Soan Garden","dropoff_title":"Blue Area","departure_from":"08:00:00","departure_to":"08:20:00","commute_days":31,"booking_id":"b1997c4a-bca7-494a-a952-cafc141457ca","room_id":"5b8cbb64-8488-4314-a7a0-6ac803ff6253"}"""
        val dto = json.decodeFromString<SeatRequestDto>(row)
        assertEquals("cccccccc-0000-0000-0000-000000000001", dto.requestId)
        assertEquals("Soan Garden", dto.approxPickupTitle)
        assertEquals("Blue Area", dto.approxDropOffTitle)
        assertEquals("5b8cbb64-8488-4314-a7a0-6ac803ff6253", dto.roomId)
    }

    @Test
    fun my_bookings_row() {
        val row = """{"id":"b1997c4a-bca7-494a-a952-cafc141457ca","seat_request_id":"cccccccc-0000-0000-0000-000000000001","post_id":"aaaaaaaa-0000-0000-0000-000000000003","passenger_id":"22222222-2222-2222-2222-222222222222","host_id":"11111111-1111-1111-1111-111111111111","seats":1,"status":"confirmed","created_at":"2026-12-06T11:11:24.742395+05:00","updated_at":"2026-12-06T11:11:24.742395+05:00","is_host":false,"other_user_id":"11111111-1111-1111-1111-111111111111","other_display_name":"Hamza R.","other_avatar_url":null,"other_verified":true,"pickup_title":"Soan Garden","dropoff_title":"Blue Area","departure_from":"08:00:00","departure_to":"08:20:00","commute_days":31,"time_zone_id":"Asia/Karachi","vehicle_make_model":null,"vehicle_color":null,"room_id":"5b8cbb64-8488-4314-a7a0-6ac803ff6253"}"""
        val dto = json.decodeFromString<BookingDto>(row)
        assertEquals("b1997c4a-bca7-494a-a952-cafc141457ca", dto.bookingId)
        assertEquals("Blue Area", dto.approxDropOffTitle)
    }

    @Test
    fun get_feed_post_row() {
        val row = """{"post_id":"aaaaaaaa-0000-0000-0000-000000000003","owner_id":"11111111-1111-1111-1111-111111111111","owner_display_name":"Hamza R.","owner_avatar_url":null,"owner_verified":true,"owner_rating":5.0,"owner_completed_commutes":1,"post_type":"ride_offer","status":"active","approx_pickup_title":"Soan Garden","approx_pickup_lat":33.61,"approx_pickup_lng":73.12,"approx_dropoff_title":"Blue Area","approx_dropoff_lat":33.71,"approx_dropoff_lng":73.06,"departure_from":"08:00:00","departure_to":"08:20:00","commute_days":31,"time_zone_id":"Asia/Karachi","note":null,"available_seats":1,"total_seats":2,"fuel_share_suggestion_pkr":null,"ac_available":false,"smoking_allowed":false,"return_departure":null,"seats_needed":null,"budget_min_pkr":null,"budget_max_pkr":null,"latest_arrival":null,"can_walk_to_pickup":null,"pickup_distance_m":null,"server_updated_at":"2026-12-06T11:11:24.720743+05:00"}"""
        val dto = json.decodeFromString<FeedPostDto>(row)
        assertEquals("aaaaaaaa-0000-0000-0000-000000000003", dto.postId)
        assertEquals(2, dto.totalSeats)
    }
}
