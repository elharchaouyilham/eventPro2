package com.example.eventPro2;

import com.example.eventPro2.config.RestAccessDeniedHandler;
import com.example.eventPro2.config.RestAuthenticationEntryPoint;
import com.example.eventPro2.config.SecurityConfig;
import com.example.eventPro2.controller.AdminController;
import com.example.eventPro2.controller.AuthController;
import com.example.eventPro2.controller.EventController;
import com.example.eventPro2.controller.PaymentController;
import com.example.eventPro2.controller.ReservationController;
import com.example.eventPro2.controller.TicketController;
import com.example.eventPro2.dto.EventCreateRequestDto;
import com.example.eventPro2.dto.EventResponseDto;
import com.example.eventPro2.dto.PaymentRequestDto;
import com.example.eventPro2.dto.PaymentResponseDto;
import com.example.eventPro2.dto.ReservationRequestDto;
import com.example.eventPro2.dto.ReservationResponseDto;
import com.example.eventPro2.dto.TicketResponseDto;
import com.example.eventPro2.entity.Client;
import com.example.eventPro2.entity.Event;
import com.example.eventPro2.entity.User;
import com.example.eventPro2.enums.UserRole;
import com.example.eventPro2.mapper.EventMapper;
import com.example.eventPro2.repository.ClientRepository;
import com.example.eventPro2.repository.EventRepository;
import com.example.eventPro2.repository.PaymentRepository;
import com.example.eventPro2.repository.ReservationRepository;
import com.example.eventPro2.repository.TicketRepository;
import com.example.eventPro2.security.CustomUserDetailsService;
import com.example.eventPro2.security.JwtService;
import com.example.eventPro2.security.UserPrincipal;
import com.example.eventPro2.service.AuthService;
import com.example.eventPro2.service.EventService;
import com.example.eventPro2.service.PaymentService;
import com.example.eventPro2.service.ReservationService;
import com.example.eventPro2.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        EventController.class,
        AuthController.class,
        AdminController.class,
        ReservationController.class,
        PaymentController.class,
        TicketController.class
})
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EventService eventService;

    @MockBean
    private EventMapper eventMapper;

    @MockBean
    private ReservationService reservationService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private TicketService ticketService;

    @MockBean
    private AuthService authService;

    @MockBean
    private EventRepository eventRepository;

    @MockBean
    private ReservationRepository reservationRepository;

    @MockBean
    private PaymentRepository paymentRepository;

    @MockBean
    private TicketRepository ticketRepository;

    @MockBean
    private ClientRepository clientRepository;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void t01_consulterEvenementsAnonymement() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());
        when(eventMapper.toResponseList(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk());
    }

    @Test
    void t02_authMeSansToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void t03_authMeAvecJwtInvalide() throws Exception {
        when(jwtService.isTokenValid("bad-token")).thenReturn(false);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer bad-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void t04_authMeAvecJwtValide() throws Exception {
        when(jwtService.isTokenValid("good-token")).thenReturn(true);
        when(jwtService.isAccessToken("good-token")).thenReturn(true);
        when(jwtService.extractEmail("good-token")).thenReturn("client@example.com");
        when(customUserDetailsService.loadUserByUsername("client@example.com"))
                .thenReturn(new UserPrincipal(principalUser()));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isOk());
    }

    @Test
    void t05_authMeAvecClient() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me").with(user("client").roles("CLIENT")))
                .andExpect(status().isOk());
    }

    @Test
    void t06_creerEvenementAvecOrganisateur() throws Exception {
        when(eventMapper.toEntity(any(EventCreateRequestDto.class))).thenReturn(new Event());
        when(eventService.createEvent(any(Event.class), anyLong())).thenReturn(new Event());
        when(eventMapper.toResponse(any(Event.class))).thenReturn(null);

        String body = """
                {
                  "title": "Concert",
                  "description": "Live",
                  "location": "Rabat",
                  "startDate": "2026-12-10T18:00:00Z",
                  "endDate": "2026-12-10T20:00:00Z",
                  "salesOpeningDate": "2026-11-01T08:00:00Z",
                  "salesClosingDate": "2026-12-09T23:59:00Z",
                  "capacity": 100,
                  "organizerId": 1,
                  "categories": [
                    {
                      "categoryId": 1,
                      "unitPrice": 150.00,
                      "totalQuantity": 50,
                      "maxQuotaPerClient": 4
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/events")
                        .with(user("organisateur").roles("ORGANISATEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void t07_creerEvenementAvecClient() throws Exception {
        String body = """
                {
                  "title": "Concert",
                  "description": "Live",
                  "location": "Rabat",
                  "startDate": "2026-12-10T18:00:00Z",
                  "endDate": "2026-12-10T20:00:00Z",
                  "salesOpeningDate": "2026-11-01T08:00:00Z",
                  "salesClosingDate": "2026-12-09T23:59:00Z",
                  "capacity": 100,
                  "organizerId": 1,
                  "categories": [
                    {
                      "categoryId": 1,
                      "unitPrice": 150.00,
                      "totalQuantity": 50,
                      "maxQuotaPerClient": 4
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/events")
                        .with(user("client").roles("CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void t08_creerReservationAvecClient() throws Exception {
        when(reservationService.createReservation(any(ReservationRequestDto.class))).thenReturn(null);

        String body = """
                {
                  "eventId": 1,
                  "clientId": 1,
                  "lines": [
                    {
                      "categoryId": 1,
                      "quantity": 2
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/reservations")
                        .with(user("client").roles("CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void t09_creerReservationAvecOrganisateur() throws Exception {
        String body = """
                {
                  "eventId": 1,
                  "clientId": 1,
                  "lines": [
                    {
                      "categoryId": 1,
                      "quantity": 2
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/reservations")
                        .with(user("organisateur").roles("ORGANISATEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void t10_checkInAvecAgentControle() throws Exception {
        when(ticketService.scanTicket("ABC")).thenReturn(null);

        mockMvc.perform(patch("/api/tickets/code/ABC/scan")
                        .with(user("agent").roles("AGENT_CONTROLE")))
                .andExpect(status().isOk());
    }

    @Test
    void t11_checkInAvecClient() throws Exception {
        mockMvc.perform(patch("/api/tickets/code/ABC/scan")
                        .with(user("client").roles("CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void t12_dashboardAvecAdmin() throws Exception {
        when(eventRepository.count()).thenReturn(0L);
        when(reservationRepository.count()).thenReturn(0L);
        when(paymentRepository.count()).thenReturn(0L);
        when(ticketRepository.count()).thenReturn(0L);
        when(clientRepository.count()).thenReturn(0L);

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void t13_dashboardAvecOrganisateur() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .with(user("organisateur").roles("ORGANISATEUR")))
                .andExpect(status().isForbidden());
    }

    private static User principalUser() {
        User user = new Client();
        user.setEmail("client@example.com");
        user.setName("Client");
        user.setPassword("encoded");
        user.setRole(UserRole.CLIENT);
        return user;
    }
}
