package jp.newbie.data.repository

import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepository
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import jp.newbie.data.entity.MessageEntity

@ApplicationScoped
class ChatMessageRepository : PanacheRepository<MessageEntity> {

    fun findHistory(limit: Int, offset: Int): List<MessageEntity> {
        return findAll(Sort.by("createdAt", Sort.Direction.Descending))
            .page(offset / limit, limit)
            .list()
    }
}
