package fr.thrx.puphub.service;

import fr.thrx.puphub.model.Command;
import fr.thrx.puphub.model.SolitudeStep;
import fr.thrx.puphub.repository.CommandRepository;
import fr.thrx.puphub.repository.SolitudeStepRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExerciseDefaults {

    private final CommandRepository commandRepository;
    private final SolitudeStepRepository solitudeStepRepository;

    @EventListener
    void onPuppyCreated(PuppyCreatedEvent event) {
        Long puppyId = event.puppyId();
        for (String name : List.of("Assis", "Couché", "Au pied", "Panier", "Reste", "Rappel")) {
            commandRepository.save(new Command(puppyId, name, true));
        }
        for (int minutes : new int[] {30, 60, 120, 240}) {
            solitudeStepRepository.save(new SolitudeStep(puppyId, minutes));
        }
    }
}
