package de.vinado.wicket.participate.ui.event;

import de.vinado.wicket.participate.ManagementApplication;
import de.vinado.wicket.participate.model.Event;
import de.vinado.wicket.participate.model.EventDetails;
import de.vinado.wicket.participate.model.InvitationStatus;
import de.vinado.wicket.participate.model.Participant;
import de.vinado.wicket.participate.model.Singer;
import de.vinado.wicket.participate.model.Voice;
import de.vinado.wicket.participate.model.filters.ParticipantFilter;
import de.vinado.wicket.participate.services.EventService;
import de.vinado.wicket.participate.ui.event.details.ParticipantTableUpdateIntent;
import de.vinado.wicket.test.SpringEnabledWicketTestCase;
import org.apache.wicket.ajax.AjaxEventBehavior;
import org.apache.wicket.event.Broadcast;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.resource.loader.ClassStringResourceLoader;
import org.apache.wicket.util.tester.TagTester;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventPanelTests extends SpringEnabledWicketTestCase {

    @MockitoBean
    private EventService eventService;

    private AjaxEventBehavior refresh;

    @Test
    void copyingAcceptedParticipants_shouldSeparateNamesAndLocalizedVoices() {
        Participant first = new Participant();
        first.setSinger(new Singer("Eva\tMaria", "=Test\nName", "eva@example.org", null));
        Participant second = new Participant();
        second.setSinger(new Singer("Käthe", "Altmann", "kaethe@example.org", Voice.ALTO));
        List<String> copies = renderClipboardValues(List.of(first, second));

        assertTrue(copies.contains("'=Test Name\tEva Maria\t\nAltmann\tKäthe\tAlt"));
        assertTrue(copies.contains("eva@example.org,kaethe@example.org"));
    }

    @Test
    void changingResponses_shouldRefreshBothCopyActions() {
        List<Participant> accepted = new ArrayList<>();
        assertTrue(renderClipboardValues(accepted).isEmpty());

        Participant singer = new Participant();
        singer.setSinger(new Singer("Maria", "Becker", "maria@example.org", Voice.ALTO));
        accepted.add(singer);
        tester.executeBehavior(refresh);
        String updated = tester.getLastResponseAsString();
        assertTrue(updated.contains("maria@example.org"));
        assertTrue(updated.contains("Becker\tMaria\tAlt"));
        assertTrue(updated.contains("new ClipboardJS("));

        accepted.clear();
        tester.executeBehavior(refresh);
        String empty = tester.getLastResponseAsString();
        assertFalse(empty.contains("data-clipboard-text"));
        assertFalse(empty.contains("new ClipboardJS("));
    }

    private List<String> renderClipboardValues(List<Participant> accepted) {
        tester.getSession().setLocale(Locale.GERMAN);
        tester.getApplication().getResourceSettings().getStringResourceLoaders()
            .add(new ClassStringResourceLoader(ManagementApplication.class));

        Event event = new Event("Probe", "Wernigerode", "", new Date(), new Date());
        EventDetails details = mock(EventDetails.class, withSettings().serializable());
        when(details.getEvent()).thenReturn(event);
        when(details.getId()).thenReturn(1L);

        when(eventService.getParticipants(event, InvitationStatus.ACCEPTED)).thenReturn(accepted);

        EventPanel panel = new EventPanel("panel", new CompoundPropertyModel<>(details), true,
            () -> null, ParticipantFilter::new);
        refresh = AjaxEventBehavior.onEvent("click", target ->
            panel.send(panel.getPage(), Broadcast.BREADTH, new ParticipantTableUpdateIntent()));
        panel.add(refresh);
        tester.startComponentInPage(panel);

        return TagTester.createTags(tester.getLastResponseAsString(),
                tag -> tag.getAttributes().containsKey("data-clipboard-text"), true).stream()
            .map(tag -> tag.getAttribute("data-clipboard-text"))
            .toList();
    }
}
