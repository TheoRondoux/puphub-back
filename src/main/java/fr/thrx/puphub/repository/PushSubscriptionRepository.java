package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.PushSubscription;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

    /** Adds the browser, or hands its endpoint over to this account with the new keys. */
    @Modifying
    @Query("""
            insert into PushSubscription (endpoint, p256dh, auth, username, createdAt)
            values (:endpoint, :p256dh, :auth, :username, :createdAt)
            on conflict (endpoint) do update set p256dh = :p256dh, auth = :auth, username = :username
            """)
    void upsert(String endpoint, String p256dh, String auth, String username, LocalDateTime createdAt);

    /** Returns 0 if the account has no such subscription. */
    @Modifying
    @Query("delete from PushSubscription s where s.endpoint = :endpoint and s.username = :username")
    int deleteOwn(String endpoint, String username);

    @Query("""
            select s from PushSubscription s, PuppyMember m
            where m.username = s.username and m.puppyId = :puppyId
            """)
    List<PushSubscription> findByPuppyId(Long puppyId);

    @Query("""
            select distinct m.puppyId from PushSubscription s, PuppyMember m
            where m.username = s.username
            """)
    List<Long> findSubscribedPuppyIds();
}
