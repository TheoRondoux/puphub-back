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
            "Panier en plastique à rebords + coussin confortable (ou support peu destructible) + plaid",
            "Gamelles (1 pour l'eau, 1 pour la nourriture - privilégier l'inox)",
            "Jouets d'interaction (à ne pas laisser traîner)",
            "Jouets d'occupation",
            "Laisse courte",
            "Longe",
            "Collier",
            "Harnais",
            "Cage de transport (optionnel)",
            "Boîte de conservation et croquettes (en priorité celles de l'élevage)");

    private static final List<String> PREPARATION = List.of(
            "Sécuriser et ranger tout ce qui est en dessous d'1 mètre",
            "Sécuriser les fils qui pendouillent",
            "Ranger les coussins du canapé et ne laisser que le sien dans un premier temps (s'il y a droit)",
            "Faire du repérage pour les futurs lieux de balade",
            "Visiter les vétérinaires aux alentours");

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
