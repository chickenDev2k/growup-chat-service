    package jp.newbie.resource

    import jakarta.annotation.security.RolesAllowed
    import jakarta.inject.Inject
    import jakarta.ws.rs.*
    import jakarta.ws.rs.core.Context
    import jakarta.ws.rs.core.MediaType
    import jakarta.ws.rs.core.SecurityContext
    import jp.newbie.data.dto.ChatHistoryResponse
    import jp.newbie.service.ChatService
    import org.eclipse.microprofile.jwt.JsonWebToken
    import java.util.UUID

    @Path("/chats")
    @Produces(MediaType.APPLICATION_JSON)
    @Consumes(MediaType.APPLICATION_JSON)
    class ChatResource {

        @Inject
        lateinit var chatService: ChatService

        /**
         * 過去のチャット履歴を取得します。
         * JWT 認証済みユーザーのみアクセス可能です。
         */

        // ChatResource.kt の修正が必要
        @GET
        @RolesAllowed("USER", "ADMIN")
        fun getChatHistory(
            @QueryParam("limit") limit: Int?,
            @QueryParam("offset") offset: Int?,
            @Context securityContext: SecurityContext,
            @Context jsonWebToken: JsonWebToken  // これを追加
        ): ChatHistoryResponse {
            // 修正: JWTからuserIdクレームを取得
            val userId = UUID.fromString(jsonWebToken.getClaim("userId"))
            // または
            // val userId = UUID.fromString(jsonWebToken.subject) // もしsubがuserIdの場合

            println("Fetching chat history for user: $userId")
            // 以下同じ...
            // ChatService で履歴取得
          // limit / offset が null の場合はデフォルト値を設定
            val l = limit ?: 50
            val o = offset ?: 0

           return chatService.findChatHistory(userId, l, o)
        }

//        @GET
//        @RolesAllowed("USER", "ADMIN")
//        fun getChatHistory(
//            @QueryParam("limit") limit: Int?,
//            @QueryParam("offset") offset: Int?,
//            @Context securityContext: SecurityContext
//        ): ChatHistoryResponse {
//            // JWT から userId を取得
//            val userId = UUID.fromString(securityContext.userPrincipal.name)
//            println("Fetching chat history for user: $userId")
//
//            // ChatService で履歴取得
//            // limit / offset が null の場合はデフォルト値を設定
//            val l = limit ?: 50
//            val o = offset ?: 0
//
//            return chatService.findChatHistory(userId, l, o)
//        }
    }