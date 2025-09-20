package jp.newbie.client

import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jp.newbie.data.dto.UserInfo
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient
import java.util.UUID

@RegisterRestClient
@Path("/api/v1/users")
interface UserMicroserviceClient {

    @GET
    @Path("/{userId}")
    fun getUserProfile(
        @PathParam("userId") userId: UUID,
        @HeaderParam("Authorization") authorization: String
    ): UserProfileDTO
}
