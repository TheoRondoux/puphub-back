package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.MemberRole;
import fr.thrx.puphub.model.PuppyMember;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PuppyMemberRepository extends JpaRepository<PuppyMember, String> {

    List<PuppyMember> findByPuppyIdOrderByJoinedAtAscUsernameAsc(Long puppyId);

    /** Returns 0 if the account already has a puppy. Unlike save, never moves it to another one. */
    @Modifying
    @Query("""
            insert into PuppyMember (username, puppyId, role, joinedAt)
            values (:username, :puppyId, :role, :joinedAt) on conflict do nothing
            """)
    int add(String username, Long puppyId, MemberRole role, LocalDateTime joinedAt);
}
