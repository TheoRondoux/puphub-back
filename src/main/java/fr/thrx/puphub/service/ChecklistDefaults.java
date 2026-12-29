package fr.thrx.puphub.service;

import fr.thrx.puphub.model.ChecklistCategory;
import fr.thrx.puphub.model.ChecklistItem;
import fr.thrx.puphub.repository.ChecklistItemRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChecklistDefaults {

    private static final List<String> EQUIPMENT = List.of(
            "Panier + coussin",
            "Gamelles (1 pour l'eau, 1 pour la nourriture)",
            "Jouets",
            "Laisse courte",
            "Longe",
            "Collier",
            "Harnais",
            "Cage de transport (optionnel)",
            "Croquettes");

    private static final List<String> PREPARATION = List.of(
            "Sécuriser les fils qui pendent");

    private final ChecklistItemRepository itemRepository;

    @EventListener
    void onPuppyCreated(PuppyCreatedEvent event) {
        insert(event.puppyId(), ChecklistCategory.EQUIPMENT, EQUIPMENT);
        insert(event.puppyId(), ChecklistCategory.PREPARATION, PREPARATION);
    }

    private void insert(Long puppyId, ChecklistCategory category, List<String> labels) {
        for (String label : labels) {
            itemRepository.save(new ChecklistItem(puppyId, label, category));
        }
    }
}
