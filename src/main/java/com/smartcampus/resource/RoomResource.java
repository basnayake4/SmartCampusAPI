package com.smartcampus.resource;

import com.smartcampus.application.DataStore;
import com.smartcampus.exception.RoomNotEmptyException;
import com.smartcampus.model.Room;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Part 2 - Room Management
 * Base path: /api/v1/rooms
 */
@Path("/rooms")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RoomResource {

    // -------------------------------------------------------------------------
    // GET /api/v1/rooms  ->  List all rooms
    // -------------------------------------------------------------------------
    @GET
    public Response getAllRooms() {
        Collection<Room> allRooms = DataStore.rooms.values();
        return Response.ok(allRooms).build();
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/rooms  ->  Create a new room
    // -------------------------------------------------------------------------
    @POST
    public Response createRoom(Room room) {
        if (room == null || room.getId() == null || room.getId().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(error("Room ID is required."))
                    .build();
        }
        if (DataStore.rooms.containsKey(room.getId())) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(error("Room with ID '" + room.getId() + "' already exists."))
                    .build();
        }
        DataStore.rooms.put(room.getId(), room);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Room created successfully.");
        response.put("room", room);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/rooms/{roomId}  ->  Get a specific room
    // -------------------------------------------------------------------------
    @GET
    @Path("/{roomId}")
    public Response getRoomById(@PathParam("roomId") String roomId) {
        Room room = DataStore.rooms.get(roomId);
        if (room == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(error("Room '" + roomId + "' not found."))
                    .build();
        }
        return Response.ok(room).build();
    }

    // -------------------------------------------------------------------------
    // DELETE /api/v1/rooms/{roomId}  ->  Delete a room (only if no sensors)
    // -------------------------------------------------------------------------
    @DELETE
    @Path("/{roomId}")
    public Response deleteRoom(@PathParam("roomId") String roomId) {
        Room room = DataStore.rooms.get(roomId);

        // Idempotency: if already gone, still return 200 (not an error)
        if (room == null) {
            return Response.ok(error("Room '" + roomId + "' does not exist or was already deleted.")).build();
        }

        // Business rule: cannot delete a room that still has sensors
        if (!room.getSensorIds().isEmpty()) {
            throw new RoomNotEmptyException(
                "Room '" + roomId + "' cannot be deleted: it still has " +
                room.getSensorIds().size() + " sensor(s) assigned to it."
            );
        }

        DataStore.rooms.remove(roomId);
        return Response.ok(Map.of("message", "Room '" + roomId + "' has been decommissioned.")).build();
    }

    // Helper to build consistent error bodies
    private Map<String, String> error(String msg) {
        return Map.of("error", msg);
    }
}
