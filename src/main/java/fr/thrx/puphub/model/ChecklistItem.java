package fr.thrx.puphub.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class ChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long puppyId;
    private String label;
    private boolean checked;

    @Enumerated(EnumType.STRING)
    private ChecklistCategory category = ChecklistCategory.PREPARATION;

    public ChecklistItem(Long puppyId, String label, ChecklistCategory category) {
        this.puppyId = puppyId;
        this.label = label;
        this.category = category;
    }
}
