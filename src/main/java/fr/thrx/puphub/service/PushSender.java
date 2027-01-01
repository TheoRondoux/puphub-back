package fr.thrx.puphub.service;

import fr.thrx.puphub.model.PushSubscription;

/** Delivery of one encrypted message to one browser. */
public interface PushSender {

    enum Outcome {
        SENT,
        /** The push service no longer knows the subscription. */
        GONE,
        FAILED
    }

    Outcome send(PushSubscription subscription, byte[] payload);
}
