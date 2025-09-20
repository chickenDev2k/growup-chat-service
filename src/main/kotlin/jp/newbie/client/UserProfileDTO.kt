package jp.newbie.client

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

// Spring BootからのレスポンスJSONに未知のプロパティがあっても、エラーにならないようにする
@JsonIgnoreProperties(ignoreUnknown = true)
data class UserProfileDTO(
    @JsonProperty("id")
    val id: UUID? = null,
    
    @JsonProperty("userId") 
    val userId: UUID? = null,
    
    @JsonProperty("name")
    val name: String? = null,
    
    @JsonProperty("username")
    val username: String? = null,
    
    @JsonProperty("email")
    val email: String? = null,
    
    @JsonProperty("introduction")
    val introduction: String? = null,
    
    @JsonProperty("profileImageUrl")
    val profileImageUrl: String? = null,
    
    @JsonProperty("avatarUrl")
    val avatarUrl: String? = null
) {
    // 実際に使用する名前を取得するヘルパープロパティ
    fun getActualName(): String = name ?: username ?: "Unknown User"
    
    // 実際に使用するアバターURLを取得するヘルパープロパティ  
    fun getActualAvatarUrl(): String? = profileImageUrl ?: avatarUrl
}
