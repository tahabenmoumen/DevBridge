package com.devbridge.presentation.devdash;

import com.devbridge.metier.entities.DeveloperMessage;
import com.devbridge.metier.entities.OfferApplication;
import com.devbridge.metier.entities.OpportunityOffer;
import com.devbridge.metier.entities.UserAccount;
import com.devbridge.metier.services.AuthService;
import com.devbridge.metier.services.ApplicationService;
import com.devbridge.metier.services.MessageService;
import com.devbridge.metier.services.OfferService;
import com.devbridge.metier.services.CompatibilityScore;
import com.devbridge.metier.services.RecommendedOffer;
import com.devbridge.ui.DashboardI18n;
import com.devbridge.ui.NavigationHelper;
import com.devbridge.ui.UserSession;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Circle;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.util.Duration;

import java.io.File;
import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class DevDashboardView extends HBox {
    private static final Duration PAGE_ANIMATION = Duration.millis(240);
    private static final Duration HOVER_ANIMATION = Duration.millis(130);
    private static final double SIDEBAR_EXPANDED_WIDTH = 278;
    private static final double SIDEBAR_COLLAPSED_WIDTH = 96;
    private static final String CUSTOM_PROFILE_TITLE = "Other / Custom";
    private static final String[] DEVELOPER_TITLES = {
            "Junior Java Developer",
            "Java / JavaFX Developer",
            "Backend Developer",
            "Spring Boot Developer",
            "Frontend Developer",
            "Full Stack Developer",
            "Mobile Developer",
            "Data Analyst",
            "Data Engineer",
            "Business Intelligence Developer",
            "Machine Learning Engineer",
            "Database / SQL Developer",
            "QA Automation Engineer",
            "UI / UX Designer",
            "DevOps Engineer",
            "Cybersecurity Analyst",
            "Product Assistant",
            "Digital Marketing Developer",
            CUSTOM_PROFILE_TITLE
    };

    private final List<NavButton> navButtons = new ArrayList<>();
    private final List<Node> sidebarCollapsibleNodes = new ArrayList<>();
    private final AuthService authService = new AuthService();
    private final ApplicationService applicationService = new ApplicationService();
    private final MessageService messageService = new MessageService();
    private final OfferService offerService = new OfferService();
    private HBox shell;
    private VBox sidebar;
    private HBox sidebarBrand;
    private Button sidebarToggle;
    private StackPane contentHost;
    private StackPane topProfileAvatar;
    private boolean darkMode;
    private boolean sidebarCollapsed;

    public DevDashboardView() {
        this(false);
    }

    public DevDashboardView(boolean openProfileAfterSignup) {
        shell = this;
        shell.getStyleClass().add("app-shell");

        contentHost = new StackPane();
        contentHost.getStyleClass().add("content-host");
        HBox.setHgrow(contentHost, Priority.ALWAYS);

        shell.getChildren().addAll(createSidebar(), contentHost);
        getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/devbridge/devbridge-dashboard.css")
        ).toExternalForm());

        navigate(openProfileAfterSignup ? DevPage.PROFILE : DevPage.DASHBOARD);
        if (openProfileAfterSignup) {
            Platform.runLater(this::showProfileCompletionAlert);
        }
    }

    private void showProfileCompletionAlert() {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.INFORMATION,
                UserSession.profileCompletionMessage()
        );
        alert.setTitle(t("Profile incomplete"));
        alert.setHeaderText(t("Complete your profile"));
        alert.getDialogPane().getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/devbridge/devbridge-dashboard.css")
        ).toExternalForm());
        alert.showAndWait();
    }

    private VBox createSidebar() {
        sidebar = new VBox(22);
        sidebar.getStyleClass().add("sidebar");
        setSidebarWidth(SIDEBAR_EXPANDED_WIDTH);

        sidebarBrand = new HBox(12);
        sidebarBrand.setAlignment(Pos.CENTER_LEFT);

        StackPane mark = new StackPane(createLabel("D", "brand-mark-text"));
        mark.getStyleClass().add("brand-mark");

        VBox brandCopy = new VBox(3);
        brandCopy.getChildren().addAll(
                createLabel("DevBridge", "brand-title"),
                createLabel("Developer Workspace", "brand-subtitle")
        );
        sidebarCollapsibleNodes.add(brandCopy);
        HBox.setHgrow(brandCopy, Priority.ALWAYS);

        sidebarToggle = createSidebarToggle();
        sidebarBrand.getChildren().addAll(mark, brandCopy, sidebarToggle);

        VBox menu = new VBox(6);
        menu.getStyleClass().add("menu");
        menu.getChildren().addAll(
                createMenuTitle("Navigation"),
                createNavButton(DevPage.DASHBOARD),
                createNavButton(DevPage.INBOX),
                createNavButton(DevPage.SEARCH),
                createNavButton(DevPage.INTERNSHIPS),
                createNavButton(DevPage.PROJECTS),
                createNavButton(DevPage.FRIENDS),
                createNavButton(DevPage.STATUS),
                createMenuTitle("Account"),
                createNavButton(DevPage.PROFILE),
                createNavButton(DevPage.NOTIFICATIONS),
                createNavButton(DevPage.SETTINGS),
                createNavButton(DevPage.LOGOUT)
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox account = new VBox(9);
        account.getStyleClass().add("account-card");
        account.getChildren().addAll(
                createLabel("Current profile", "mini-label"),
                createLabel(currentUserName(), "account-name"),
                createStatusLine("Available for internship"),
                createAccountProgress("Profile quality", "82%")
        );
        sidebarCollapsibleNodes.add(account);

        sidebar.getChildren().addAll(sidebarBrand, menu, spacer);
        return sidebar;
    }

    private Button createSidebarToggle() {
        Button button = new Button();
        button.getStyleClass().add("sidebar-toggle");
        button.setGraphic(createIcon(Icon.CHEVRON_LEFT));
        Tooltip.install(button, new Tooltip(t("Collapse menu")));
        button.setOnAction(event -> toggleSidebar());
        attachHover(button, 1.04, -1);
        return button;
    }

    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        sidebar.getStyleClass().remove("collapsed");
        if (sidebarCollapsed) {
            sidebar.getStyleClass().add("collapsed");
        }

        setSidebarWidth(sidebarCollapsed ? SIDEBAR_COLLAPSED_WIDTH : SIDEBAR_EXPANDED_WIDTH);
        sidebarBrand.setSpacing(sidebarCollapsed ? 6 : 12);

        for (Node node : sidebarCollapsibleNodes) {
            node.setVisible(!sidebarCollapsed);
            node.setManaged(!sidebarCollapsed);
        }

        for (NavButton button : navButtons) {
            button.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);
            button.setSpacing(sidebarCollapsed ? 0 : 12);
        }

        sidebarToggle.setGraphic(createIcon(sidebarCollapsed ? Icon.CHEVRON_RIGHT : Icon.CHEVRON_LEFT));
        Tooltip.install(sidebarToggle, new Tooltip(t(sidebarCollapsed ? "Expand menu" : "Collapse menu")));
    }

    private void setSidebarWidth(double width) {
        sidebar.setMinWidth(width);
        sidebar.setPrefWidth(width);
        sidebar.setMaxWidth(width);
    }

    private Label createMenuTitle(String text) {
        Label title = createLabel(text, "menu-title");
        sidebarCollapsibleNodes.add(title);
        return title;
    }

    private NavButton createNavButton(DevPage page) {
        NavButton item = new NavButton(page);
        item.getStyleClass().add("nav-button");
        item.setAlignment(Pos.CENTER_LEFT);
        item.setSpacing(12);

        Label text = createLabel(page.menuTitle, "nav-text");
        sidebarCollapsibleNodes.add(text);

        item.getChildren().addAll(createIcon(page.icon), text);
        item.setOnMouseClicked(event -> navigate(page));
        Tooltip.install(item, new Tooltip(t(page.menuTitle)));
        attachHover(item, 1.012, -1);
        navButtons.add(item);
        return item;
    }

    private void navigate(DevPage page) {
        if (page == DevPage.LOGOUT) {
            logout();
            return;
        }

        markActive(page);

        Node nextPage = switch (page) {
            case DASHBOARD -> createDashboardPage();
            case INBOX -> createInboxPage();
            case SEARCH -> createSearchPage();
            case INTERNSHIPS -> createInternshipsPage();
            case PROJECTS -> createProjectsPage();
            case FRIENDS -> createFriendsPage();
            case STATUS -> createStatusPage();
            case PROFILE -> createProfilePage();
            case NOTIFICATIONS -> createNotificationsPage();
            case SETTINGS -> createSettingsPage();
            case LOGOUT -> createDashboardPage();
        };

        showPage(nextPage);
    }

    private void markActive(DevPage page) {
        for (NavButton button : navButtons) {
            button.getStyleClass().remove("active");
            if (button.page == page) {
                button.getStyleClass().add("active");
            }
        }
    }

    private void showPage(Node nextPage) {
        if (contentHost.getChildren().isEmpty()) {
            contentHost.getChildren().setAll(nextPage);
            playPageIn(nextPage);
            return;
        }

        Node oldPage = contentHost.getChildren().get(0);
        FadeTransition fadeOut = new FadeTransition(Duration.millis(110), oldPage);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(event -> {
            contentHost.getChildren().setAll(nextPage);
            playPageIn(nextPage);
        });
        fadeOut.play();
    }

    private void openDeveloperConversation(UserAccount contact) {
        markActive(DevPage.INBOX);
        showPage(createDeveloperConversationPage(contact));
    }

    private void logout() {
        UserSession.clear();
        NavigationHelper.navigateTo(shell, "/fxml/Intro.fxml", "Welcome");
    }

    private void playPageIn(Node page) {
        page.setOpacity(0);
        page.setTranslateY(14);

        FadeTransition fade = new FadeTransition(PAGE_ANIMATION, page);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(PAGE_ANIMATION, page);
        slide.setToY(0);

        new ParallelTransition(fade, slide).play();
    }

    private ScrollPane createDashboardPage() {
        VBox page = createPage(
                "Dashboard",
                "Overview of your applications, messages, opportunities, and progress."
        );

        HBox hero = createHero();
        GridPane metrics = createMetricGrid();

        page.getChildren().addAll(hero, metrics);
        return wrap(page);
    }

    private HBox createHero() {
        HBox hero = new HBox(18);
        hero.getStyleClass().add("hero");
        hero.setAlignment(Pos.CENTER_LEFT);

        VBox copy = new VBox(13);
        copy.getStyleClass().addAll("surface", "hero-main");
        Label title = createLabel("Welcome to your developer workspace", "hero-title");
        Label text = createParagraph(
                "Track your applications, discover internships and projects that match your skills, and stay connected with DevBridge companies."
        );

        HBox actions = new HBox(10);
        Button explore = createButton("Explore offers", "primary-button", Icon.SEARCH);
        explore.setOnAction(event -> navigate(DevPage.SEARCH));
        Button profile = createButton("Complete profile", "secondary-button", Icon.USER);
        profile.setOnAction(event -> navigate(DevPage.PROFILE));
        actions.getChildren().addAll(explore, profile);

        copy.getChildren().addAll(
                createStatusLine("Available for internship"),
                title,
                text,
                createHeroFacts(),
                actions
        );
        HBox.setHgrow(copy, Priority.ALWAYS);

        VBox score = new VBox(12);
        score.getStyleClass().addAll("surface", "score-card");
        Label description = createParagraph("Clear portfolio, visible skills, fast replies to recruiters.");
        score.getChildren().addAll(
                createLabel("Profile score", "score-label"),
                createLabel("82", "score-value"),
                description,
                createProgressRow("Profile", 232, "excellent"),
                createProgressRow("Portfolio", 196, "good"),
                createProgressRow("Activity", 212, "excellent")
        );

        hero.getChildren().addAll(copy, score);
        attachHover(copy, 1.004, -2);
        attachHover(score, 1.006, -2);
        return hero;
    }

    private HBox createHeroFacts() {
        HBox facts = new HBox(10);
        facts.getChildren().addAll(
                createFact("Applications", "24", "blue"),
                createFact("Interviews", "4", "violet"),
                createFact("Tracked projects", "9", "cyan")
        );
        return facts;
    }

    private VBox createFact(String label, String value, String accent) {
        VBox fact = new VBox(7);
        fact.getStyleClass().addAll("fact-card", "fact-" + accent);
        Region line = new Region();
        line.getStyleClass().add("fact-accent");
        line.setPrefHeight(3);
        fact.getChildren().addAll(line, createLabel(label, "fact-label"), createLabel(value, "fact-value"));
        HBox.setHgrow(fact, Priority.ALWAYS);
        return fact;
    }

    private HBox createProgressRow(String title, int width, String variant) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        Label label = createLabel(title, "progress-label");
        label.setPrefWidth(72);

        StackPane track = new StackPane();
        track.getStyleClass().add("progress-track");
        track.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(track, Priority.ALWAYS);

        Region fill = new Region();
        fill.getStyleClass().addAll("progress-fill", variant);
        fill.setPrefWidth(width);
        fill.setMaxWidth(width);
        track.getChildren().add(fill);

        row.getChildren().addAll(label, track);
        return row;
    }

    private GridPane createMetricGrid() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("metric-grid");
        grid.setHgap(14);
        grid.setVgap(14);
        addEqualColumns(grid, 4);

        long applications = developerApplicationCount();
        grid.add(createMetricCard(String.valueOf(applications), "Applications", "status tracked", Icon.DOCUMENT), 0, 0);
        grid.add(createMetricCard(String.valueOf(loadPublishedOffers(50).size()), "Visible offers", "published", Icon.SEARCH), 1, 0);
        grid.add(createMetricCard(String.valueOf(loadPublishedInternships().size()), "Internships", "available", Icon.STATUS), 2, 0);
        grid.add(createMetricCard(String.valueOf(loadPublishedProjects().size()), "Projects", "available", Icon.BRIEFCASE), 3, 0);
        return grid;
    }

    private VBox createMetricCard(String value, String label, String trend, Icon icon) {
        VBox card = new VBox(12);
        card.getStyleClass().addAll("surface", "metric-card");
        card.setMaxWidth(Double.MAX_VALUE);

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        StackPane iconBox = new StackPane(createIcon(icon));
        iconBox.getStyleClass().add("metric-icon");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        top.getChildren().addAll(iconBox, spacer, badge(trend, "trend-badge", 116));

        card.getChildren().addAll(
                top,
                createLabel(value, "metric-value"),
                createLabel(label, "metric-label"),
                createSparkline(),
                createLabel("Updated now", "metric-footnote")
        );
        attachHover(card, 1.018, -3);
        return card;
    }

    private HBox createSparkline() {
        HBox line = new HBox(4);
        line.setAlignment(Pos.BOTTOM_LEFT);
        int[] heights = {14, 20, 17, 26, 22, 34, 28, 38};
        for (int height : heights) {
            Region bar = new Region();
            bar.getStyleClass().add("spark-bar");
            bar.setPrefSize(9, height);
            line.getChildren().add(bar);
        }
        return line;
    }

    private VBox createApplicationsTable() {
        VBox table = new VBox();
        table.getStyleClass().add("table");
        table.getChildren().add(createTableHeader("Opportunity", "Company", "Status", "Match", "Action"));
        List<OfferApplication> applications = loadDeveloperApplications();
        if (applications.isEmpty()) {
            table.getChildren().add(createEmptyOfferTableRow("No applications sent"));
        } else {
            for (OfferApplication application : applications) {
                table.getChildren().add(createApplicationRow(application));
            }
        }
        return table;
    }

    private HBox createApplicationRow(OfferApplication application) {
        HBox row = createApplicationRow(
                application.getOffer().getTitle(),
                application.getOffer().getCompany().getDisplayName(),
                application.displayStatus(),
                compatibilityScoreFor(application.getOffer()).displayScore()
        );
        Node last = row.getChildren().get(row.getChildren().size() - 1);
        if (last instanceof Button button) {
            button.setOnAction(event -> openOfferDetails(application.getOffer()));
        }
        return row;
    }

    private HBox createApplicationRow(String title, String company, String status, String score) {
        HBox row = createTableRow();

        HBox opportunity = new HBox(10);
        opportunity.setAlignment(Pos.CENTER_LEFT);
        opportunity.setPrefWidth(190);
        StackPane icon = new StackPane(createIcon(Icon.DOCUMENT));
        icon.getStyleClass().add("row-icon");
        opportunity.getChildren().addAll(icon, new VBox(3,
                createLabel(title, "row-title"),
                createLabel("Recent application", "row-subtitle")
        ));

        row.getChildren().addAll(
                opportunity,
                tableText(company, 125),
                badge(status, "stage-badge", 94),
                compatibilityBadge(scoreFromDisplay(score), 64),
                createButton("View", "ghost-button", Icon.CHEVRON_RIGHT)
        );
        return row;
    }

    private VBox createRecommendedOffersTable() {
        VBox table = new VBox();
        table.getStyleClass().add("table");
        table.getChildren().add(createTableHeader("Offer", "Type", "Mode", "Match", ""));

        List<RecommendedOffer> offers = loadRecommendedOffers(6);
        if (offers.isEmpty()) {
            table.getChildren().add(createEmptyOfferTableRow("No published offers yet"));
        } else {
            for (RecommendedOffer recommendation : offers) {
                table.getChildren().add(createOfferTableRow(recommendation.offer(), recommendation.displayScore()));
            }
        }
        return table;
    }

    private HBox createOfferTableRow(OpportunityOffer offer) {
        return createOfferTableRow(offer, compatibilityScoreFor(offer).displayScore());
    }

    private HBox createOfferTableRow(OpportunityOffer offer, String match) {
        HBox row = createOfferTableRow(
                offer.getTitle(),
                offer.displayType(),
                offer.getWorkMode(),
                match
        );
        Node last = row.getChildren().get(row.getChildren().size() - 1);
        if (last instanceof Button button) {
            button.setText("Details");
            button.setOnAction(event -> openOfferDetails(offer));
        }
        return row;
    }

    private HBox createOfferTableRow(String title, String type, String mode, String match) {
        HBox row = createTableRow();

        HBox offer = new HBox(10);
        offer.setAlignment(Pos.CENTER_LEFT);
        offer.setPrefWidth(190);
        StackPane icon = new StackPane(createIcon(type.equals("Internship") ? Icon.DOCUMENT : Icon.BRIEFCASE));
        icon.getStyleClass().add("row-icon");
        offer.getChildren().addAll(icon, createLabel(title, "row-title"));

        row.getChildren().addAll(
                offer,
                tableText(type, 125),
                tableText(mode, 94),
                compatibilityBadge(scoreFromDisplay(match), 64),
                createButton("Apply", "ghost-button", Icon.CHEVRON_RIGHT)
        );
        return row;
    }

    private HBox createEmptyOfferTableRow(String message) {
        HBox row = createTableRow();
        row.getChildren().add(tableText(message, 469));
        return row;
    }

    private HBox createTableHeader(String first, String second, String third, String fourth, String fifth) {
        HBox header = new HBox(14);
        header.getStyleClass().add("table-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.getChildren().addAll(
                tableHeading(first, 190),
                tableHeading(second, 125),
                tableHeading(third, 94),
                tableHeading(fourth, 64),
                tableHeading(fifth, 96)
        );
        return header;
    }

    private HBox createTableRow() {
        HBox row = new HBox(14);
        row.getStyleClass().add("table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Label tableHeading(String text, double width) {
        Label label = createLabel(text, "table-heading");
        label.setPrefWidth(width);
        return label;
    }

    private Label tableText(String text, double width) {
        Label label = createLabel(text, "table-text");
        label.setPrefWidth(width);
        label.setWrapText(true);
        return label;
    }

    private VBox createQuickActions() {
        VBox actions = new VBox(10);
        actions.getChildren().addAll(
                createWideAction("Find an internship", "Explore published internship offers.", DevPage.INTERNSHIPS, Icon.DOCUMENT),
                createWideAction("Find a project", "Discover projects for your portfolio.", DevPage.PROJECTS, Icon.BRIEFCASE),
                createWideAction("Open inbox", "Reply to companies and mentors.", DevPage.INBOX, Icon.INBOX),
                createWideAction("Update profile", "Add skills, resume, and links.", DevPage.PROFILE, Icon.USER)
        );
        return actions;
    }

    private HBox createWideAction(String title, String subtitle, DevPage page, Icon icon) {
        StackPane iconBox = new StackPane(createIcon(icon));
        iconBox.getStyleClass().add("action-icon");

        VBox copy = new VBox(3, createLabel(title, "action-title"), createLabel(subtitle, "action-subtitle"));
        HBox.setHgrow(copy, Priority.ALWAYS);

        HBox action = new HBox(12, iconBox, copy, createIcon(Icon.CHEVRON_RIGHT));
        action.getStyleClass().add("wide-action");
        action.setAlignment(Pos.CENTER_LEFT);
        action.setOnMouseClicked(event -> navigate(page));
        attachHover(action, 1.008, -1);
        return action;
    }

    private VBox createNotificationStack() {
        VBox stack = new VBox(10);
        List<OfferApplication> applications = loadDeveloperApplications();
        if (applications.isEmpty()) {
            stack.getChildren().add(createNoticeRow("No application updates yet", "Apply to offers to receive company replies."));
            return stack;
        }
        applications.stream().limit(3).forEach(application -> stack.getChildren().add(
                createNoticeRow(
                        application.getOffer().getCompany().getDisplayName() + " - " + application.displayStatus(),
                        application.getOffer().getTitle() + " - " + formatMessageTime(application.getUpdatedAt())
                )
        ));
        return stack;
    }

    private HBox createNoticeRow(String title, String subtitle) {
        HBox row = new HBox(10);
        row.getStyleClass().add("notice-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().addAll(createDot(), new VBox(3,
                createLabel(title, "row-title"),
                createLabel(subtitle, "row-subtitle")
        ));
        return row;
    }

    private VBox createProfileHealthPanel() {
        VBox panel = new VBox(10);
        panel.getChildren().addAll(
                createHealthRow("Completeness", "82%"),
                createHealthRow("Visibility", "Very good"),
                createHealthRow("Average response", "2 h"),
                createButton("View my profile", "primary-button", Icon.USER)
        );
        ((Button) panel.getChildren().get(3)).setOnAction(event -> navigate(DevPage.PROFILE));
        return panel;
    }

    private HBox createHealthRow(String label, String value) {
        HBox row = new HBox(12);
        row.getStyleClass().add("health-row");
        row.setAlignment(Pos.CENTER_LEFT);
        Label name = createLabel(label, "health-label");
        HBox.setHgrow(name, Priority.ALWAYS);
        row.getChildren().addAll(name, createLabel(value, "health-value"));
        return row;
    }

    private ScrollPane createInboxPage() {
        VBox page = createPage(
                "Inbox",
                "Messages from developer contacts and company replies."
        );

        HBox layout = new HBox(18);
        layout.setAlignment(Pos.TOP_LEFT);
        VBox developerMessages = createDeveloperInboxPanel();

        VBox messages = new VBox(12);
        messages.getStyleClass().addAll("surface", "form-panel");
        messages.getChildren().add(createSectionHeader("Application messages", ""));
        List<OfferApplication> applications = loadDeveloperApplications();
        boolean hasMessages = false;
        for (OfferApplication application : applications) {
            if (application.getCompanyMessage() != null && !application.getCompanyMessage().isBlank()) {
                messages.getChildren().add(createDeveloperMessageCard(application));
                hasMessages = true;
            }
        }
        if (!hasMessages) {
            messages.getChildren().add(createNoticeRow("No messages yet", "Resume requests and company replies will appear here."));
        }

        developerMessages.setPrefWidth(360);
        HBox.setHgrow(messages, Priority.ALWAYS);
        layout.getChildren().addAll(developerMessages, messages);
        page.getChildren().add(layout);
        return wrap(page);
    }

    private VBox createDeveloperInboxPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().addAll("surface", "form-panel");
        panel.getChildren().add(createSectionHeader("Developer messages", ""));

        List<DeveloperMessage> feed = loadDeveloperMessageFeed();
        Map<Long, DeveloperMessage> latestByContact = new LinkedHashMap<>();
        for (DeveloperMessage message : feed) {
            UserAccount contact = otherParticipant(message);
            if (contact != null) {
                latestByContact.putIfAbsent(contact.id(), message);
            }
        }

        if (latestByContact.isEmpty()) {
            panel.getChildren().add(createNoticeRow("No conversations", "Open Contacts to send your first message."));
            Button friends = createButton("View contacts", "secondary-button", Icon.USERS);
            friends.setOnAction(event -> navigate(DevPage.FRIENDS));
            panel.getChildren().add(friends);
            return panel;
        }

        for (DeveloperMessage message : latestByContact.values()) {
            UserAccount contact = otherParticipant(message);
            if (contact != null) {
                panel.getChildren().add(createDeveloperConversationRow(contact, message));
            }
        }
        return panel;
    }

    private HBox createDeveloperConversationRow(UserAccount contact, DeveloperMessage latest) {
        String prefix = isCurrentSender(latest) ? "Me: " : "";
        HBox row = createMessageRow(
                contact.displayName(),
                prefix + shorten(latest.getBody(), 72),
                formatMessageTime(latest.getCreatedAt()),
                false
        );
        row.setOnMouseClicked(event -> openDeveloperConversation(contact));
        return row;
    }

    private ScrollPane createDeveloperConversationPage(UserAccount contact) {
        VBox page = createPage(
                "Conversation",
                "Private conversation with " + contact.displayName()
        );

        HBox layout = new HBox(18);
        layout.setAlignment(Pos.TOP_LEFT);

        VBox thread = new VBox(14);
        thread.getStyleClass().addAll("surface", "conversation-preview");
        HBox header = new HBox(12, createAvatar(initials(contact.displayName())), new VBox(4,
                createLabel(contact.displayName(), "preview-title"),
                createLabel(firstNonBlank(contact.profileTitle(), contact.email()), "preview-subtitle")
        ));
        header.setAlignment(Pos.CENTER_LEFT);
        thread.getChildren().addAll(header, new Separator(), createLabel("Messages", "preview-section-title"));

        List<DeveloperMessage> messages = loadDeveloperConversation(contact.id());
        if (messages.isEmpty()) {
            thread.getChildren().add(createNoticeRow("No messages yet", "Write a message to start the conversation."));
        } else {
            for (DeveloperMessage message : messages) {
                thread.getChildren().add(createDeveloperMessageBubble(message));
            }
        }

        TextArea input = createTextArea("");
        input.setPromptText(t("Write a message..."));
        input.setPrefRowCount(3);
        Button send = createButton("Send", "primary-button", Icon.SEND);
        send.setOnAction(event -> sendDeveloperMessage(contact, input.getText()));
        HBox actions = new HBox(10, send);
        actions.setAlignment(Pos.CENTER_RIGHT);
        thread.getChildren().addAll(createField("New message", input), actions);
        HBox.setHgrow(thread, Priority.ALWAYS);

        VBox contactCard = createDeveloperContactCard(contact);
        contactCard.setPrefWidth(290);
        layout.getChildren().addAll(thread, contactCard);
        page.getChildren().add(layout);
        return wrap(page);
    }

    private HBox createDeveloperMessageBubble(DeveloperMessage message) {
        boolean own = isCurrentSender(message);
        VBox bubble = new VBox(6);
        bubble.getStyleClass().addAll("developer-message-bubble", own ? "sent" : "received");
        bubble.getChildren().addAll(
                createLabel(own ? "Me" : message.getSender().displayName(), "message-meta"),
                createPreviewMessage(message.getBody()),
                createLabel(formatMessageTime(message.getCreatedAt()), "message-meta")
        );

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        if (own) {
            row.getChildren().addAll(spacer, bubble);
        } else {
            row.getChildren().addAll(bubble, spacer);
        }
        return row;
    }

    private VBox createDeveloperMessageCard(OfferApplication application) {
        VBox card = new VBox(10);
        card.getStyleClass().add("pipeline-card");
        card.getChildren().addAll(
                new HBox(10, iconBox(Icon.INBOX), new VBox(4,
                        createLabel(application.getOffer().getCompany().getDisplayName(), "row-title"),
                        createLabel(application.getOffer().getTitle() + " - " + application.displayStatus(), "row-subtitle")
                )),
                createPreviewMessage(application.getCompanyMessage())
        );
        TextArea reply = createTextArea(firstNonBlank(application.getDeveloperMessage(), "Hello,\n\nThank you for your reply. I am sending my resume to confirm my application."));
        TextField cv = createInput(firstNonBlank(application.getCvReference(), ""));
        cv.setPromptText(t("Choose a PDF resume"));
        Button send = createButton("Send resume", "primary-button", Icon.SEND);
        send.setOnAction(event -> sendDeveloperReply(application, reply.getText(), cv.getText()));
        card.getChildren().addAll(
                createField("Message", reply),
                createField("Resume PDF", createResumePdfPicker(cv)),
                send
        );
        return card;
    }

    private HBox createMessageRow(String sender, String preview, String time, boolean selected) {
        HBox row = new HBox(12);
        row.getStyleClass().add("message-row");
        if (selected) {
            row.getStyleClass().add("selected");
        }
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().addAll(
                createAvatar(initials(sender)),
                new VBox(4, createLabel(sender, "row-title"), createLabel(preview, "row-subtitle")),
                badge(time, "stage-badge", 62)
        );
        return row;
    }

    private HBox createResumePdfPicker(TextField target) {
        HBox picker = new HBox(10);
        picker.setAlignment(Pos.CENTER_LEFT);
        target.setVisible(false);
        target.setManaged(false);

        HBox selectedPdf = new HBox(10);
        selectedPdf.getStyleClass().add("notice-row");
        selectedPdf.setAlignment(Pos.CENTER_LEFT);
        selectedPdf.setMaxWidth(Double.MAX_VALUE);
        Label fileName = createLabel(pdfFileName(target.getText()), "row-title");
        Label status = createLabel(target.getText().isBlank() ? "No PDF selected" : "PDF selected", "row-subtitle");
        VBox copy = new VBox(3, fileName, status);
        HBox.setHgrow(copy, Priority.ALWAYS);
        selectedPdf.getChildren().addAll(iconBox(Icon.DOCUMENT), copy);
        HBox.setHgrow(selectedPdf, Priority.ALWAYS);

        Button choose = createButton("Choose PDF", "secondary-button", Icon.DOCUMENT);
        choose.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose resume PDF");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
            File file = chooser.showOpenDialog(target.getScene() != null ? target.getScene().getWindow() : null);
            if (file != null) {
                target.setText(file.toURI().toString());
                fileName.setText(file.getName());
                status.setText("PDF selected");
            }
        });
        picker.getChildren().addAll(target, selectedPdf, choose);
        return picker;
    }

    private String pdfFileName(String reference) {
        if (reference == null || reference.isBlank()) {
            return "Resume PDF";
        }
        try {
            URI uri = URI.create(reference.trim());
            Path path = "file".equalsIgnoreCase(uri.getScheme()) ? Paths.get(uri) : Path.of(uri.getPath());
            Path name = path.getFileName();
            return name == null ? "Resume PDF" : name.toString();
        } catch (Exception e) {
            return "Resume PDF";
        }
    }

    private VBox createConversationPreview() {
        VBox preview = new VBox(16);
        preview.getStyleClass().addAll("surface", "conversation-preview");
        preview.getChildren().addAll(
                createLabel("SoftNova RH", "preview-title"),
                createLabel("JavaFX Internship - hybrid Casablanca", "preview-subtitle"),
                new Separator(),
                createLabel("Discussion", "preview-section-title"),
                createPreviewMessage("Hello Yassine, we are looking for a Java profile who can build a modern desktop interface."),
                createPreviewMessage("Hello, I am interested. I can share a JavaFX prototype and my GitHub portfolio."),
                createPreviewMessage("Perfect. Can you confirm your availability for an interview on Thursday morning?"),
                createLabel("Details", "preview-section-title"),
                createPreviewDetail("Status", "Interview proposed"),
                createPreviewDetail("Priority", "High"),
                createPreviewDetail("Last activity", "Today at 10:40")
        );

        HBox reply = new HBox(10);
        reply.setAlignment(Pos.CENTER_LEFT);
        TextField input = createInput("");
        input.setPromptText(t("Write a reply..."));
        HBox.setHgrow(input, Priority.ALWAYS);
        reply.getChildren().addAll(input, createButton("Send", "primary-button", Icon.SEND));
        preview.getChildren().add(reply);
        return preview;
    }

    private Label createPreviewMessage(String text) {
        Label message = createParagraph(text);
        message.getStyleClass().add("preview-message");
        return message;
    }

    private HBox createPreviewDetail(String label, String value) {
        HBox row = new HBox(10);
        row.getStyleClass().add("preview-detail-row");
        row.setAlignment(Pos.CENTER_LEFT);
        Label name = createLabel(label, "preview-detail-label");
        HBox.setHgrow(name, Priority.ALWAYS);
        row.getChildren().addAll(name, createLabel(value, "preview-detail-value"));
        return row;
    }

    private HBox createCompatibilityDetail(CompatibilityScore compatibility) {
        HBox row = new HBox(10);
        row.getStyleClass().add("preview-detail-row");
        row.setAlignment(Pos.CENTER_LEFT);
        Label name = createLabel("Compatibility", "preview-detail-label");
        HBox.setHgrow(name, Priority.ALWAYS);
        row.getChildren().addAll(name, compatibilityBadge(compatibility, 150));
        return row;
    }

    private ScrollPane createSearchPage() {
        VBox page = createPage(
                "Search",
                "Quickly find internships, projects, companies, and useful contacts."
        );

        VBox form = new VBox(16);
        form.getStyleClass().addAll("surface", "form-panel");
        GridPane fields = new GridPane();
        fields.setHgap(14);
        fields.setVgap(14);
        addEqualColumns(fields, 4);
        fields.add(createField("Keywords", createInput("Java, JavaFX, Spring")), 0, 0);
        fields.add(createField("Type", createCombo("All opportunities", "Internships", "Projects", "Companies")), 1, 0);
        fields.add(createField("City", createCombo("All cities", "Casablanca", "Rabat", "Marrakech", "Remote")), 2, 0);
        fields.add(createField("Mode", createCombo("All modes", "Hybrid", "Remote", "On-site")), 3, 0);
        form.getChildren().addAll(createSectionHeader("Advanced search", ""), fields, createButton("Search", "primary-button", Icon.SEARCH));

        page.getChildren().addAll(
                form,
                createPanel("Recommended results", createOpportunityBoard(loadRecommendedOfferCards(loadRecommendedOffers(9))))
        );
        return wrap(page);
    }

    private ScrollPane createInternshipsPage() {
        VBox page = createPage(
                "Internship offers",
                "Available internships to develop your professional experience."
        );
        page.getChildren().add(createFilteredOffersPanel(loadPublishedInternships()));
        return wrap(page);
    }

    private ScrollPane createProjectsPage() {
        VBox page = createPage(
                "Project offers",
                "Short missions to strengthen your portfolio with concrete deliverables."
        );
        page.getChildren().add(createFilteredOffersPanel(loadPublishedProjects()));
        return wrap(page);
    }

    private VBox createFilteredOffersPanel(List<OpportunityOffer> offers) {
        VBox panel = new VBox(14);
        panel.getStyleClass().addAll("surface", "form-panel");

        TextField keywords = createInput("");
        keywords.setPromptText(t("Search title, category, description..."));
        ComboBox<String> mode = createCombo("All modes", "Remote", "Hybrid", "On-site");
        ComboBox<String> score = createCombo("Any score", "60%+", "80%+");
        Button applyFilters = createButton("Apply filters", "primary-button", Icon.SEARCH);

        GridPane filters = new GridPane();
        filters.setHgap(14);
        filters.setVgap(14);
        addEqualColumns(filters, 4);
        filters.add(createField("Keywords", keywords), 0, 0);
        filters.add(createField("Mode", mode), 1, 0);
        filters.add(createField("Compatibility", score), 2, 0);
        filters.add(applyFilters, 3, 0);

        GridPane board = createOpportunityBoard(loadOfferCards(offers));
        applyFilters.setOnAction(event -> board.getChildren().setAll(
                createOpportunityBoard(loadOfferCards(filterOffers(offers, keywords.getText(), mode.getValue(), score.getValue()))).getChildren()
        ));
        panel.getChildren().addAll(createSectionHeader("Filters", ""), filters, board);
        return panel;
    }

    private List<OpportunityOffer> filterOffers(List<OpportunityOffer> offers, String keywords, String mode, String scoreFilter) {
        String query = keywords == null ? "" : keywords.trim().toLowerCase();
        int minScore = "80%+".equals(scoreFilter) ? 80 : "60%+".equals(scoreFilter) ? 60 : 0;
        return offers.stream()
                .filter(offer -> "All modes".equals(mode) || offer.getWorkMode().equalsIgnoreCase(mode))
                .filter(offer -> query.isBlank()
                        || (offer.getTitle() + " " + offer.getCategory() + " " + offer.getDescription())
                        .toLowerCase().contains(query))
                .filter(offer -> compatibilityScoreFor(offer).score() >= minScore)
                .toList();
    }

    private GridPane createOpportunityBoard(List<VBox> cards) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        addEqualColumns(grid, 3);
        for (int i = 0; i < cards.size(); i++) {
            grid.add(cards.get(i), i % 3, i / 3);
        }
        return grid;
    }

    private List<VBox> loadOfferCards(List<OpportunityOffer> offers) {
        List<VBox> cards = new ArrayList<>();
        for (OpportunityOffer offer : offers) {
            cards.add(createOpportunityCard(offer));
        }
        if (cards.isEmpty()) {
            cards.add(createEmptyOpportunityCard());
        }
        return cards;
    }

    private List<VBox> loadRecommendedOfferCards(List<RecommendedOffer> recommendations) {
        List<VBox> cards = new ArrayList<>();
        for (RecommendedOffer recommendation : recommendations) {
            cards.add(createOpportunityCard(recommendation.offer(), recommendation.displayScore(), recommendation.reason()));
        }
        if (cards.isEmpty()) {
            cards.add(createEmptyOpportunityCard());
        }
        return cards;
    }

    private VBox createOpportunityCard(OpportunityOffer offer, String match, String description) {
        VBox card = createOpportunityCard(
                offer.getTitle(),
                offer.getCompany().getDisplayName(),
                offer.getDuration() + " - " + offer.getWorkMode(),
                offer.getCategory(),
                match,
                offer.isInternship() ? Icon.DOCUMENT : Icon.BRIEFCASE,
                description
        );
        Node last = card.getChildren().get(card.getChildren().size() - 1);
        if (last instanceof Button button) {
            button.setOnAction(event -> openOfferDetails(offer));
        }
        return card;
    }

    private VBox createOpportunityCard(OpportunityOffer offer) {
        CompatibilityScore compatibility = compatibilityScoreFor(offer);
        VBox card = createOpportunityCard(
                offer.getTitle(),
                offer.getCompany().getDisplayName(),
                offer.getDuration() + " · " + offer.getWorkMode(),
                offer.getCategory(),
                compatibility.displayScore(),
                offer.isInternship() ? Icon.DOCUMENT : Icon.BRIEFCASE,
                offer.getDescription()
        );
        Node last = card.getChildren().get(card.getChildren().size() - 1);
        if (last instanceof Button button) {
            button.setOnAction(event -> openOfferDetails(offer));
        }
        return card;
    }

    private VBox createOpportunityCard(String title, String company, String meta, String skills, String match, Icon icon) {
        return createOpportunityCard(
                title,
                company,
                meta,
                skills,
                match,
                icon,
                "An opportunity aligned with your profile and your interest in clean desktop interfaces."
        );
    }

    private VBox createOpportunityCard(String title, String company, String meta, String skills,
                                       String match, Icon icon, String description) {
        VBox card = new VBox(13);
        card.getStyleClass().addAll("surface", "opportunity-card");
        card.setMaxWidth(Double.MAX_VALUE);
        Label descriptionLabel = createParagraph(shorten(description, 180));
        card.getChildren().addAll(
                new HBox(10, iconBox(icon), new VBox(4,
                        createLabel(title, "row-title"),
                        createLabel(company + " · " + meta, "row-subtitle")
                )),
                createTagRow(skills.split(", ")),
                compatibilityBadge(scoreFromDisplay(match), 104),
                descriptionLabel,
                createButton("View details", "primary-button", Icon.CHEVRON_RIGHT)
        );
        attachHover(card, 1.012, -2);
        return card;
    }

    private VBox createEmptyOpportunityCard() {
        VBox card = new VBox(13);
        card.getStyleClass().addAll("surface", "opportunity-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.getChildren().addAll(
                new HBox(10, iconBox(Icon.SEARCH), new VBox(4,
                        createLabel("No offers available", "row-title"),
                        createLabel("New offers published by companies will appear here.", "row-subtitle")
                )),
                createButton("Refresh", "secondary-button", Icon.SEARCH)
        );
        attachHover(card, 1.012, -2);
        return card;
    }

    private void openOfferDetails(OpportunityOffer offer) {
        Node page = createOfferDetailsPage(offer);
        contentHost.getChildren().setAll(page);
        playPageIn(page);
    }

    private ScrollPane createOfferDetailsPage(OpportunityOffer offer) {
        VBox page = createPage(
                "Offer details",
                offer.getTitle() + " · " + offer.getCompany().getDisplayName()
        );

        VBox details = new VBox(14);
        details.getStyleClass().addAll("surface", "form-panel");
        CompatibilityScore compatibility = compatibilityScoreFor(offer);
        details.getChildren().addAll(
                createSectionHeader(offer.getTitle(), offer.displayType()),
                createPreviewDetail("Company", offer.getCompany().getDisplayName()),
                createCompatibilityDetail(compatibility),
                createField("Why this score", createParagraph(compatibility.reason())),
                createPreviewDetail("Category", offer.getCategory()),
                createPreviewDetail("Duration", offer.getDuration()),
                createPreviewDetail("Mode", offer.getWorkMode()),
                createField("Description", createParagraph(offer.getDescription()))
        );

        Optional<OfferApplication> existingApplication = loadDeveloperApplication(offer);
        TextArea coverLetter = createTextArea("Hello, I am interested in this offer and would like to present my profile.");
        Button apply = createButton(existingApplication.isPresent() ? "Already applied" : "Apply", "primary-button", Icon.SEND);
        if (existingApplication.isPresent()) {
            apply.setDisable(true);
            details.getChildren().add(createPreviewDetail("Status", existingApplication.get().displayStatus()));
            details.getChildren().add(createField("Application timeline", createApplicationTimeline(existingApplication.get())));
            if (existingApplication.get().getCompanyMessage() != null && !existingApplication.get().getCompanyMessage().isBlank()) {
                details.getChildren().add(createField("Company message", createParagraph(existingApplication.get().getCompanyMessage())));
                TextArea reply = createTextArea(firstNonBlank(existingApplication.get().getDeveloperMessage(), "Hello,\n\nThank you for your reply. I am sending my resume to confirm my application."));
                TextField cv = createInput(firstNonBlank(existingApplication.get().getCvReference(), ""));
                cv.setPromptText(t("Choose a PDF resume"));
                Button sendCv = createButton("Send resume", "primary-button", Icon.SEND);
                sendCv.setOnAction(event -> sendDeveloperReply(existingApplication.get(), reply.getText(), cv.getText()));
                details.getChildren().addAll(createField("Reply", reply), createField("Resume PDF", createResumePdfPicker(cv)), sendCv);
            }
        } else {
            apply.setOnAction(event -> applyToOffer(offer, coverLetter.getText()));
            details.getChildren().add(createField("Application message", coverLetter));
        }

        Button back = createButton("Back to offers", "secondary-button", Icon.CHEVRON_LEFT);
        back.setOnAction(event -> navigate(offer.isInternship() ? DevPage.INTERNSHIPS : DevPage.PROJECTS));
        HBox actions = new HBox(10, back, apply);
        actions.setAlignment(Pos.CENTER_RIGHT);
        details.getChildren().add(actions);

        page.getChildren().add(details);
        return wrap(page);
    }

    private VBox createApplicationTimeline(OfferApplication application) {
        VBox timeline = new VBox(8);
        timeline.getChildren().add(createNoticeRow("Applied", formatMessageTime(application.getCreatedAt())));
        if (OfferApplication.STATUS_REVIEWED.equals(application.getStatus())
                || OfferApplication.STATUS_EVALUATION.equals(application.getStatus())
                || OfferApplication.STATUS_ACCEPTED.equals(application.getStatus())
                || OfferApplication.STATUS_REJECTED.equals(application.getStatus())) {
            timeline.getChildren().add(createNoticeRow("Company reviewed", formatMessageTime(application.getUpdatedAt())));
        }
        if (application.getCompanyMessage() != null && !application.getCompanyMessage().isBlank()) {
            timeline.getChildren().add(createNoticeRow("CV requested", "Send your resume PDF from this page or Inbox."));
        }
        if (application.getCvReference() != null && !application.getCvReference().isBlank()) {
            timeline.getChildren().add(createNoticeRow("Resume sent", pdfFileName(application.getCvReference())));
        }
        if (OfferApplication.STATUS_ACCEPTED.equals(application.getStatus())
                || OfferApplication.STATUS_REJECTED.equals(application.getStatus())) {
            timeline.getChildren().add(createNoticeRow("Final decision", application.displayStatus()));
        }
        return timeline;
    }

    private void applyToOffer(OpportunityOffer offer, String coverLetter) {
        try {
            applicationService.apply(
                    offer.getId() == null ? 0 : offer.getId(),
                    UserSession.getUserId(),
                    coverLetter
            );
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.INFORMATION,
                    "Application sent. The company will receive a notification."
            ).showAndWait();
            navigate(DevPage.STATUS);
        } catch (RuntimeException e) {
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.ERROR,
                    e.getMessage() == null ? "Could not apply to this offer." : e.getMessage()
            ).showAndWait();
        }
    }

    private void sendDeveloperReply(OfferApplication application, String message, String cvReference) {
        try {
            if (!isPdfReference(cvReference)) {
                new javafx.scene.control.Alert(
                        javafx.scene.control.Alert.AlertType.ERROR,
                        "Please choose a PDF resume before sending."
                ).showAndWait();
                return;
            }
            applicationService.sendDeveloperReply(
                    UserSession.getUserId(),
                    application.getId() == null ? 0 : application.getId(),
                    message,
                    cvReference
            );
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.INFORMATION,
                    "Message and resume sent. The company will see them in its Inbox."
            ).showAndWait();
            navigate(DevPage.INBOX);
        } catch (RuntimeException e) {
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.ERROR,
                    e.getMessage() == null ? "Could not send the message." : e.getMessage()
            ).showAndWait();
        }
    }

    private boolean isPdfReference(String cvReference) {
        return cvReference != null && cvReference.trim().toLowerCase().endsWith(".pdf");
    }

    private List<OpportunityOffer> loadPublishedOffers(int limit) {
        try {
            return offerService.listPublishedOffers(limit);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<OpportunityOffer> loadPublishedInternships() {
        try {
            return offerService.listPublishedInternships();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<OpportunityOffer> loadPublishedProjects() {
        try {
            return offerService.listPublishedProjects();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<RecommendedOffer> loadRecommendedOffers(int limit) {
        try {
            return offerService.recommendOffersForDeveloper(UserSession.getUserId(), limit);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<OfferApplication> loadDeveloperApplications() {
        try {
            return applicationService.listDeveloperApplications(UserSession.getUserId());
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<UserAccount> loadDeveloperContacts() {
        try {
            return messageService.listDeveloperContacts(UserSession.getUserId());
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<DeveloperMessage> loadDeveloperMessageFeed() {
        try {
            return messageService.listMessageFeed(UserSession.getUserId());
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<DeveloperMessage> loadDeveloperConversation(long contactId) {
        try {
            return messageService.loadConversation(UserSession.getUserId(), contactId);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private void sendDeveloperMessage(UserAccount contact, String body) {
        try {
            messageService.sendMessage(UserSession.getUserId(), contact.id(), body);
            openDeveloperConversation(contact);
        } catch (RuntimeException e) {
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.ERROR,
                    e.getMessage() == null ? "Could not send the message." : e.getMessage()
            ).showAndWait();
        }
    }

    private Optional<OfferApplication> loadDeveloperApplication(OpportunityOffer offer) {
        try {
            return applicationService.findDeveloperApplication(
                    offer.getId() == null ? 0 : offer.getId(),
                    UserSession.getUserId()
            );
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private long developerApplicationCount() {
        try {
            return applicationService.countDeveloperApplications(UserSession.getUserId());
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private String matchFor(OpportunityOffer offer) {
        String profile = (UserSession.getSkills() + " " + UserSession.getProfileTitle()).toLowerCase();
        String offerText = (offer.getTitle() + " " + offer.getCategory() + " " + offer.getDescription()).toLowerCase();
        int score = 72;
        for (String token : profile.split("[^a-z0-9+#.]+")) {
            if (token.length() > 1 && offerText.contains(token)) {
                score += 6;
            }
        }
        return Math.min(score, 98) + "%";
    }

    private String compatibilityFor(OpportunityOffer offer) {
        CompatibilityScore compatibility = compatibilityScoreFor(offer);
        return compatibility.displayScore() + " - " + compatibility.level();
    }

    private CompatibilityScore compatibilityScoreFor(OpportunityOffer offer) {
        try {
            return offerService.compatibilityForDeveloper(
                    UserSession.getUserId(),
                    offer.getId() == null ? 0 : offer.getId()
            );
        } catch (RuntimeException e) {
            int score = Integer.parseInt(matchFor(offer).replace("%", ""));
            return new CompatibilityScore(score, "Calculated from your profile and the offer description.");
        }
    }

    private Label compatibilityBadge(CompatibilityScore compatibility, double width) {
        Label label = createLabel(compatibility.displayScore(), "compatibility-badge");
        label.getStyleClass().add(compatibilityStyle(compatibility.score()));
        label.setPrefWidth(width);
        label.setMinWidth(width);
        return label;
    }

    private CompatibilityScore scoreFromDisplay(String value) {
        try {
            String numeric = value == null ? "" : value.replace("%", "").replace("match", "").trim();
            return new CompatibilityScore(Integer.parseInt(numeric), "");
        } catch (RuntimeException e) {
            return new CompatibilityScore(0, "");
        }
    }

    private String compatibilityStyle(int score) {
        if (score >= 80) {
            return "compatibility-high";
        }
        if (score >= 60) {
            return "compatibility-medium";
        }
        return "compatibility-low";
    }

    private String shorten(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return "Description coming soon.";
        }
        String clean = value.trim();
        if (clean.length() <= maxLength) {
            return clean;
        }
        return clean.substring(0, maxLength - 3) + "...";
    }

    private ScrollPane createFriendsPage() {
        if (UserSession.getUserId() >= 0) {
            return createDeveloperFriendsPage();
        }

        VBox page = createPage(
                "Contacts",
                "Professional network, mentors, and active DevBridge contacts."
        );

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        addEqualColumns(grid, 3);
        grid.add(createPersonCard("Nora Belkacem", "Tech recruiter - PixelForge", "3 active Java offers", "Message"), 0, 0);
        grid.add(createPersonCard("Amine Rahal", "Backend developer", "Mutual contact with AtlasTech", "Profile"), 1, 0);
        grid.add(createPersonCard("Salma Idrissi", "Java mentor - DevBridge", "Available this week", "Schedule"), 2, 0);
        grid.add(createPersonCard("Omar Naji", "Project manager - AtlasTech", "CRM project in progress", "Reply"), 0, 1);
        grid.add(createPersonCard("Aya Rami", "QA engineer", "Shares testing resources", "Add"), 1, 1);
        grid.add(createPersonCard("Khalid Nouri", "JavaFX developer", "Similar portfolio", "Follow"), 2, 1);
        page.getChildren().add(grid);
        return wrap(page);
    }

    private ScrollPane createDeveloperFriendsPage() {
        VBox page = createPage(
                "Contacts",
                "Developer contacts and active DevBridge peers."
        );

        List<UserAccount> contacts = loadDeveloperContacts();
        if (contacts.isEmpty()) {
            VBox empty = new VBox(12);
            empty.getStyleClass().addAll("surface", "form-panel");
            empty.getChildren().addAll(
                    createSectionHeader("No other developers", ""),
                    createParagraph("Create a second developer account to test messages between contacts.")
            );
            page.getChildren().add(empty);
            return wrap(page);
        }

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        addEqualColumns(grid, 3);
        for (int i = 0; i < contacts.size(); i++) {
            grid.add(createDeveloperContactCard(contacts.get(i)), i % 3, i / 3);
        }
        page.getChildren().add(grid);
        return wrap(page);
    }

    private VBox createDeveloperContactCard(UserAccount contact) {
        String role = firstNonBlank(contact.profileTitle(), firstNonBlank(contact.getExpertiseLevel(), "DevBridge Developer"));
        String meta = firstNonBlank(contact.location(), contact.email());
        VBox card = new VBox(13);
        card.getStyleClass().addAll("surface", "developer-card");
        Button message = createButton("Message", "secondary-button", Icon.SEND);
        message.setOnAction(event -> openDeveloperConversation(contact));
        card.getChildren().addAll(
                new HBox(10, createAvatar(initials(contact.displayName())), new VBox(4,
                        createLabel(contact.displayName(), "row-title"),
                        createLabel(role, "row-subtitle")
                )),
                createParagraph(meta),
                message
        );
        attachHover(card, 1.012, -2);
        return card;
    }

    private VBox createPersonCard(String name, String role, String meta, String action) {
        VBox card = new VBox(13);
        card.getStyleClass().addAll("surface", "developer-card");
        card.getChildren().addAll(
                new HBox(10, createAvatar(initials(name)), new VBox(4,
                        createLabel(name, "row-title"),
                        createLabel(role, "row-subtitle")
                )),
                createParagraph(meta),
                createButton(action, "secondary-button", Icon.CHEVRON_RIGHT)
        );
        attachHover(card, 1.012, -2);
        return card;
    }

    private ScrollPane createStatusPage() {
        VBox page = createPage(
                "Status",
                "Availability, visibility, and recent profile activity."
        );

        HBox layout = new HBox(18);
        VBox status = new VBox(14);
        status.getStyleClass().addAll("surface", "form-panel");
        status.getChildren().addAll(
                createSectionHeader("Availability", ""),
                createStatusOption("Available for internship", "Companies can contact you.", true),
                createStatusOption("Open to projects", "You accept short missions.", false),
                createStatusOption("Busy this week", "Hide non-urgent invitations.", false),
                createButton("Update", "primary-button", Icon.STATUS)
        );

        VBox timeline = new VBox(10);
        timeline.getStyleClass().addAll("surface", "form-panel");
        timeline.getChildren().addAll(
                createSectionHeader("My applications", String.valueOf(developerApplicationCount())),
                createApplicationsTable()
        );
        HBox.setHgrow(timeline, Priority.ALWAYS);
        layout.getChildren().addAll(status, timeline);
        page.getChildren().add(layout);
        return wrap(page);
    }

    private HBox createStatusOption(String title, String subtitle, boolean selected) {
        HBox row = new HBox(12);
        row.getStyleClass().add("setting-row");
        if (selected) {
            row.getStyleClass().add("selected");
        }
        row.setAlignment(Pos.CENTER_LEFT);
        VBox copy = new VBox(3, createLabel(title, "row-title"), createLabel(subtitle, "row-subtitle"));
        HBox.setHgrow(copy, Priority.ALWAYS);
        ToggleButton toggle = new ToggleButton(selected ? "Active" : "Choose");
        toggle.getStyleClass().add("premium-toggle");
        toggle.setSelected(selected);
        row.getChildren().addAll(createDot(), copy, toggle);
        return row;
    }

    private HBox createDecisionRow(String company, String subtitle, String status, String variant) {
        HBox row = new HBox(12);
        row.getStyleClass().add("notice-row");
        row.setAlignment(Pos.CENTER_LEFT);
        Label companyLabel = createLabel(company, "row-title");
        Label subtitleLabel = createLabel(subtitle, "row-subtitle");
        HBox text = new HBox(10, companyLabel, subtitleLabel);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label statusBadge = createLabel(status, "decision-badge");
        statusBadge.getStyleClass().add(variant);

        row.getChildren().addAll(createDot(), text, statusBadge);
        return row;
    }

    private ScrollPane createProfilePage() {
        String displayName = currentUserName();
        String profileTitle = clean(UserSession.getProfileTitle());
        String location = clean(UserSession.getLocation());
        String portfolio = clean(UserSession.getPortfolio());
        String skills = clean(UserSession.getSkills());
        String about = clean(UserSession.getAbout());
        TextField nameField = createInput(displayName);
        ComboBox<String> titleField = createTitleCombo(profileTitle);
        TextField locationField = createInput(location, "Example: Casablanca - Remote possible");
        TextField portfolioField = createInput(portfolio, "Example: github.com/your-name or your portfolio URL");
        TextField skillsField = createInput(skills, "Example: Java, JavaFX, Spring Boot, SQL, Git");
        TextArea aboutArea = createTextArea(about, "Example: Developer motivated by clean interfaces, structured code, and useful business applications.");
        Button updateButton = createButton("Update", "primary-button", Icon.USER);
        updateButton.setOnAction(event -> updateDeveloperProfile(
                nameField.getText(),
                selectedDeveloperTitle(titleField),
                locationField.getText(),
                portfolioField.getText(),
                skillsField.getText(),
                aboutArea.getText()
        ));
        VBox page = createPage(
                "My Profile",
                "Present your background, skills, and key projects."
        );

        HBox layout = new HBox(18);
        VBox profile = new VBox(14);
        profile.getStyleClass().addAll("surface", "profile-card");

        StackPane avatar = createAvatar(initials(displayName));
        setAvatarSize(avatar, 72);
        Region status = new Region();
        configureProfileStatus(status);
        avatar.getChildren().add(status);
        StackPane.setAlignment(status, Pos.BOTTOM_RIGHT);
        applyProfileImage(avatar, UserSession.getProfileImageUri(), status);

        Button uploadPhoto = createButton("Add photo", "secondary-button", Icon.USER);
        uploadPhoto.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose a profile photo");
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
            );
            File file = chooser.showOpenDialog(uploadPhoto.getScene() != null ? uploadPhoto.getScene().getWindow() : null);
            if (file != null) {
                String imageUri = file.toURI().toString();
                UserSession.setProfileImageUri(imageUri);
                applyProfileImage(avatar, imageUri, status);
                refreshTopProfileAvatar();
                try {
                    authService.updateProfileImage(UserSession.getUserId(), imageUri);
                } catch (RuntimeException ignored) {
                    // The selected picture should still show even if persistence fails.
                }
            }
        });

        profile.getChildren().addAll(
                avatar,
                createProfileTitle(displayName),
                createLabel("Junior Java Developer", "row-subtitle"),
                badge("Available", "score-badge", 96),
                uploadPhoto,
                createButton("Update", "primary-button", Icon.USER)
        );

        VBox details = new VBox(14);
        details.getStyleClass().addAll("surface", "form-panel");
        details.getChildren().addAll(
                createSectionHeader("Public information", ""),
                createField("Full name", createInput(displayName)),
                createField("Title", createInput("Junior Java Developer")),
                createField("Location", createInput("Casablanca - Remote possible")),
                createField("Portfolio", createInput("github.com/yassine-devbridge")),
                createField("Skills", createTagRow("Java", "JavaFX", "Spring Boot", "SQL", "Git", "JUnit")),
                createField("About", createTextArea("Developer motivated by clean desktop interfaces, well-structured projects, and useful applications for business teams."))
        );
        ((Label) profile.getChildren().get(2)).setText(firstNonBlank(profileTitle, "Complete your title"));
        ((Button) profile.getChildren().get(5)).setOnAction(event -> updateDeveloperProfile(
                nameField.getText(),
                selectedDeveloperTitle(titleField),
                locationField.getText(),
                portfolioField.getText(),
                skillsField.getText(),
                aboutArea.getText()
        ));
        details.getChildren().setAll(
                createSectionHeader("Public information", ""),
                createField("Full name", nameField),
                createField("Title", titleField),
                createField("Location", locationField),
                createField("Portfolio", portfolioField),
                createField("Skills", skillsField),
                createField("About", aboutArea)
        );
        HBox.setHgrow(details, Priority.ALWAYS);
        layout.getChildren().addAll(profile, details);
        page.getChildren().add(layout);
        return wrap(page);
    }

    private ScrollPane createNotificationsPage() {
        VBox page = createPage(
                "Notifications",
                "Important alerts related to your applications, messages, and recommendations."
        );

        List<OfferApplication> applications = loadDeveloperApplications();
        VBox today = new VBox(10);
        today.getStyleClass().addAll("surface", "form-panel");
        today.getChildren().add(createSectionHeader("Applications", String.valueOf(applications.size())));
        if (applications.isEmpty()) {
            today.getChildren().add(createNoticeRow("No applications sent", "Apply to an offer to track replies here."));
        } else {
            for (OfferApplication application : applications) {
                today.getChildren().add(createNoticeRow(
                        application.getOffer().getCompany().getDisplayName() + " · " + application.getOffer().getTitle(),
                        "Status: " + application.displayStatus()
                ));
            }
        }

        VBox older = new VBox(10);
        older.getStyleClass().addAll("surface", "form-panel");
        older.getChildren().addAll(
                createSectionHeader("This week", "3"),
                createNoticeRow("AtlasTech proposed an interview", "Yesterday"),
                createNoticeRow("DevBridge Mentor commented on your resume", "Monday"),
                createNoticeRow("CloudWay received your application", "Friday")
        );

        page.getChildren().addAll(today, older);
        return wrap(page);
    }

    private ScrollPane createSettingsPage() {
        VBox page = createPage(
                "Settings",
                "Local preferences for the developer interface."
        );

        VBox settings = new VBox(18);

        VBox account = new VBox(10);
        account.getStyleClass().addAll("surface", "form-panel");
        account.getChildren().addAll(
                createSectionHeader("Account", ""),
                createSettingRow("Receive offer notifications", "Alerts for recommended internships and projects.", true),
                createSettingRow("Show my status to companies", "Make your availability visible.", true),
                createSettingRow("Allow recruiter messages", "Receive direct invitations.", true),
                createSettingRow("Compact dashboard mode", "Show fewer details in lists.", false)
        );

        VBox appearance = new VBox(14);
        appearance.getStyleClass().addAll("surface", "form-panel");
        appearance.getChildren().addAll(
                createSectionHeader("Appearance", ""),
                createField("Theme", createThemeToggle()),
                createField("Language", createLanguageSelector()),
                createButton("Save", "primary-button", Icon.SLIDERS)
        );

        settings.getChildren().addAll(account, appearance);
        page.getChildren().add(settings);
        return wrap(page);
    }

    private HBox createSettingRow(String title, String subtitle, boolean selected) {
        HBox row = new HBox(12);
        row.getStyleClass().add("setting-row");
        row.setAlignment(Pos.CENTER_LEFT);
        VBox copy = new VBox(3, createLabel(title, "row-title"), createLabel(subtitle, "row-subtitle"));
        HBox.setHgrow(copy, Priority.ALWAYS);
        ToggleButton toggle = new ToggleButton(selected ? "On" : "Off");
        toggle.getStyleClass().add("premium-toggle");
        toggle.setSelected(selected);
        toggle.setOnAction(event -> toggle.setText(toggle.isSelected() ? "On" : "Off"));
        row.getChildren().addAll(copy, toggle);
        return row;
    }

    private ScrollPane createLogoutPage() {
        VBox page = createPage("Logout", "Confirmation for leaving the developer workspace.");
        VBox card = new VBox(15);
        card.getStyleClass().addAll("surface", "logout-card");
        card.getChildren().addAll(
                createLabel("End developer session", "hero-title"),
                createParagraph("You can return to the dashboard or close the application."),
                new HBox(10,
                        createButton("Back to dashboard", "secondary-button", Icon.DASHBOARD),
                        createButton("Logout", "primary-button", Icon.LOGOUT)
                )
        );
        ((Button) ((HBox) card.getChildren().get(2)).getChildren().get(0)).setOnAction(event -> navigate(DevPage.DASHBOARD));
        ((Button) ((HBox) card.getChildren().get(2)).getChildren().get(1)).setOnAction(event -> logout());
        page.getChildren().add(card);
        return wrap(page);
    }

    private VBox createPage(String title, String subtitle) {
        VBox page = new VBox(20);
        page.getStyleClass().add("page");
        page.setPadding(new Insets(28, 32, 36, 32));
        page.getChildren().add(createTopBar(title, subtitle));
        return page;
    }

    private HBox createTopBar(String title, String subtitle) {
        HBox topBar = new HBox(16);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox heading = new VBox(4, createLabel(title, "page-title"), createLabel(subtitle, "page-subtitle"));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        TextField search = new TextField();
        search.getStyleClass().add("search-field");
        search.setPromptText(t("Quick search"));
        search.setPrefWidth(250);

        topBar.getChildren().addAll(heading, spacer, search, createTopProfile());
        return topBar;
    }

    private ToggleButton createThemeToggle() {
        ToggleButton toggle = new ToggleButton(t(darkMode ? "Dark" : "Light"));
        toggle.getStyleClass().add("theme-toggle");
        toggle.setSelected(darkMode);
        toggle.setGraphic(createIcon(darkMode ? Icon.MOON : Icon.SUN));
        toggle.setOnAction(event -> {
            darkMode = toggle.isSelected();
            toggle.setText(t(darkMode ? "Dark" : "Light"));
            toggle.setGraphic(createIcon(darkMode ? Icon.MOON : Icon.SUN));
            applyTheme();
        });
        attachHover(toggle, 1.015, -1);
        return toggle;
    }

    private ComboBox<String> createLanguageSelector() {
        ComboBox<String> language = createCombo("English");
        language.setValue("English");
        language.setDisable(true);
        return language;
    }

    private void rebuildDashboard(DevPage page) {
        navButtons.clear();
        sidebarCollapsibleNodes.clear();
        contentHost = new StackPane();
        contentHost.getStyleClass().add("content-host");
        HBox.setHgrow(contentHost, Priority.ALWAYS);
        shell.getChildren().setAll(createSidebar(), contentHost);
        navigate(page);
    }

    private void applyTheme() {
        shell.getStyleClass().remove("dark-mode");
        if (darkMode) {
            shell.getStyleClass().add("dark-mode");
        }
    }

    private HBox createTopProfile() {
        String displayName = currentUserName();
        topProfileAvatar = createAvatar(initials(displayName));
        setAvatarSize(topProfileAvatar, 36);
        Region status = new Region();
        configureProfileStatus(status);
        topProfileAvatar.getChildren().add(status);
        StackPane.setAlignment(status, Pos.BOTTOM_RIGHT);
        applyProfileImage(topProfileAvatar, UserSession.getProfileImageUri(), status);

        VBox identity = new VBox(3);
        identity.getChildren().addAll(
                createTopProfileName(displayName),
                createLabel("Java Developer", "top-profile-role")
        );
        HBox.setHgrow(identity, Priority.ALWAYS);

        Label profileBadge = createLabel("Active", "top-profile-badge");
        Node chevron = createIcon(Icon.CHEVRON_DOWN);
        chevron.getStyleClass().add("top-profile-chevron");

        HBox profile = new HBox(11, topProfileAvatar, identity, profileBadge, chevron);
        profile.getStyleClass().add("top-profile");
        profile.setAlignment(Pos.CENTER_LEFT);
        profile.setOnMouseClicked(event -> navigate(DevPage.PROFILE));
        attachHover(profile, 1.008, -1);
        return profile;
    }

    private String currentUserName() {
        String name = UserSession.getDisplayName();
        return name == null || name.isBlank() ? "User" : name;
    }

    private void refreshTopProfileAvatar() {
        if (topProfileAvatar == null) {
            return;
        }

        Region status = new Region();
        configureProfileStatus(status);
        if (!applyProfileImage(topProfileAvatar, UserSession.getProfileImageUri(), status)) {
            topProfileAvatar.getChildren().setAll(createLabel(initials(currentUserName()), "avatar-text"), status);
        }
        StackPane.setAlignment(status, Pos.BOTTOM_RIGHT);
    }

    private void updateDeveloperProfile(String displayName, String profileTitle, String location,
                                        String portfolio, String skills, String about) {
        try {
            authService.updateDeveloperProfile(
                    UserSession.getUserId(),
                    displayName,
                    profileTitle,
                    location,
                    portfolio,
                    skills,
                    about
            );
            UserSession.updateDeveloperProfile(displayName, profileTitle, location, portfolio, skills, about);
            navigate(DevPage.PROFILE);
        } catch (RuntimeException e) {
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.ERROR,
                    "Could not update profile. Check the database."
            ).showAndWait();
        }
    }

    private HBox createTopPill(String text) {
        HBox pill = new HBox(8, createDot(), createLabel(text, "top-pill-text"));
        pill.getStyleClass().add("top-pill");
        pill.setAlignment(Pos.CENTER_LEFT);
        return pill;
    }

    private VBox createPanel(String title, Node content) {
        VBox panel = new VBox(13);
        panel.getStyleClass().add("panel");
        panel.getChildren().addAll(createSectionHeader(title, ""), content);
        return panel;
    }

    private HBox createSectionHeader(String title, String badgeText) {
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label titleLabel = createLabel(title, "section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().add(titleLabel);
        if (!badgeText.isBlank()) {
            header.getChildren().addAll(spacer, badge(badgeText, "stage-badge", 56));
        }
        return header;
    }

    private VBox createField(String label, Node control) {
        VBox field = new VBox(7, createLabel(label, "field-label"), control);
        field.getStyleClass().add("field");
        if (control instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        return field;
    }

    private TextField createInput(String text) {
        TextField field = new TextField(text);
        field.getStyleClass().add("premium-input");
        return field;
    }

    private TextField createInput(String text, String prompt) {
        TextField field = createInput(text);
        field.setPromptText(t(prompt));
        return field;
    }

    private TextArea createTextArea(String text) {
        TextArea area = new TextArea(text);
        area.getStyleClass().add("premium-text-area");
        area.setWrapText(true);
        area.setPrefRowCount(5);
        return area;
    }

    private TextArea createTextArea(String text, String prompt) {
        TextArea area = createTextArea(text);
        area.setPromptText(t(prompt));
        return area;
    }

    private ComboBox<String> createCombo(String... values) {
        ComboBox<String> combo = new ComboBox<>();
        combo.getItems().addAll(values);
        combo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(String value) {
                return t(value);
            }

            @Override
            public String fromString(String value) {
                return DashboardI18n.source(value);
            }
        });
        if (values.length > 0) {
            combo.setValue(values[0]);
        }
        combo.getStyleClass().add("premium-combo");
        combo.setMaxWidth(Double.MAX_VALUE);
        return combo;
    }

    private ComboBox<String> createTitleCombo(String currentValue) {
        ComboBox<String> combo = createCombo(DEVELOPER_TITLES);
        combo.setEditable(true);
        combo.setPromptText(t("Select or type your title"));
        if (currentValue != null && !currentValue.isBlank()) {
            if (!combo.getItems().contains(currentValue)) {
                combo.getItems().add(currentValue);
            }
            combo.setValue(currentValue);
        } else {
            combo.setValue(null);
            if (combo.getEditor() != null) {
                combo.getEditor().clear();
                combo.getEditor().setPromptText(t("Example: Junior Java Developer"));
            }
        }
        return combo;
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String selectedDeveloperTitle(ComboBox<String> title) {
        String editorText = title.getEditor() == null ? "" : title.getEditor().getText();
        String value = DashboardI18n.source(editorText == null || editorText.isBlank() ? title.getValue() : editorText);
        if (CUSTOM_PROFILE_TITLE.equals(value)) {
            return "";
        }
        return value == null ? "" : value.trim();
    }

    private HBox createTagRow(String... tags) {
        HBox row = new HBox(8);
        row.getStyleClass().add("tag-row");
        for (String tag : tags) {
            row.getChildren().add(badge(tag, "tag", 0));
        }
        return row;
    }

    private ScrollPane wrap(VBox page) {
        ScrollPane scrollPane = new ScrollPane(page);
        scrollPane.getStyleClass().add("page-scroll");
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scrollPane;
    }

    private HBox createStatusLine(String text) {
        HBox status = new HBox(8, createDot(), createLabel(text, "status-text"));
        status.getStyleClass().add("status-line");
        status.setAlignment(Pos.CENTER_LEFT);
        return status;
    }

    private Region createDot() {
        Region dot = new Region();
        dot.getStyleClass().add("status-dot");
        return dot;
    }

    private VBox createAccountProgress(String label, String value) {
        VBox box = new VBox(6);
        box.getStyleClass().add("account-progress");
        HBox line = new HBox(8);
        line.setAlignment(Pos.CENTER_LEFT);
        Label name = createLabel(label, "account-progress-label");
        HBox.setHgrow(name, Priority.ALWAYS);
        line.getChildren().addAll(name, createLabel(value, "account-progress-value"));

        StackPane track = new StackPane();
        track.getStyleClass().add("account-progress-track");
        track.setAlignment(Pos.CENTER_LEFT);
        Region fill = new Region();
        fill.getStyleClass().add("account-progress-fill");
        fill.setPrefWidth(138);
        fill.setMaxWidth(138);
        track.getChildren().add(fill);

        box.getChildren().addAll(line, track);
        return box;
    }

    private Button createButton(String text, String styleClass, Icon icon) {
        Button button = new Button(t(text));
        button.getStyleClass().add(styleClass);
        button.setGraphic(createIcon(icon));
        button.setMinWidth(Region.USE_PREF_SIZE);
        attachHover(button, 1.018, -2);
        return button;
    }

    private Button createIconButton(Icon icon, String tooltip) {
        Button button = new Button();
        button.getStyleClass().add("icon-button");
        button.setGraphic(createIcon(icon));
        Tooltip.install(button, new Tooltip(t(tooltip)));
        attachHover(button, 1.02, -2);
        return button;
    }

    private Label createParagraph(String text) {
        Label label = createLabel(text, "paragraph");
        label.setWrapText(true);
        return label;
    }

    private Label createLabel(String text, String styleClass) {
        Label label = new Label(t(text));
        label.getStyleClass().add(styleClass);
        return label;
    }

    private String t(String text) {
        return DashboardI18n.t(text);
    }

    private Label badge(String text, String styleClass, double width) {
        Label label = createLabel(text, styleClass);
        if (width > 0) {
            label.setPrefWidth(width);
            label.setMinWidth(width);
        }
        return label;
    }

    private StackPane createAvatar(String text) {
        StackPane avatar = new StackPane(createLabel(text, "avatar-text"));
        avatar.getStyleClass().add("avatar");
        return avatar;
    }

    private void setAvatarSize(StackPane avatar, double size) {
        avatar.setMinSize(size, size);
        avatar.setPrefSize(size, size);
        avatar.setMaxSize(size, size);
    }

    private void configureProfileStatus(Region status) {
        status.getStyleClass().add("top-profile-status");
        status.setMinSize(10, 10);
        status.setPrefSize(10, 10);
        status.setMaxSize(10, 10);
    }

    private ImageView createAvatarImageView(Image image, StackPane avatar) {
        ImageView imageView = new ImageView(image);
        imageView.setViewport(centerSquareViewport(image));
        imageView.fitWidthProperty().bind(avatar.widthProperty());
        imageView.fitHeightProperty().bind(avatar.heightProperty());
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);

        Circle clip = new Circle();
        clip.centerXProperty().bind(avatar.widthProperty().divide(2));
        clip.centerYProperty().bind(avatar.heightProperty().divide(2));
        clip.radiusProperty().bind(Bindings.min(avatar.widthProperty(), avatar.heightProperty()).divide(2));
        imageView.setClip(clip);
        return imageView;
    }

    private boolean applyProfileImage(StackPane avatar, String imageUri, Region status) {
        if (imageUri == null || imageUri.isBlank()) {
            return false;
        }

        Image image = new Image(imageUri, 1024, 1024, true, true, false);
        if (image.isError()) {
            return false;
        }

        avatar.getChildren().setAll(createAvatarImageView(image, avatar), status);
        StackPane.setAlignment(status, Pos.BOTTOM_RIGHT);
        avatar.requestLayout();
        return true;
    }

    private Rectangle2D centerSquareViewport(Image image) {
        double width = image.getWidth();
        double height = image.getHeight();
        double size = Math.min(width, height);
        return new Rectangle2D((width - size) / 2, (height - size) / 2, size, size);
    }

    private boolean isCurrentSender(DeveloperMessage message) {
        return message.getSender().getId() != null
                && message.getSender().getId().equals(UserSession.getUserId());
    }

    private UserAccount otherParticipant(DeveloperMessage message) {
        if (message.getSender().getId() != null
                && message.getSender().getId().equals(UserSession.getUserId())) {
            return message.getReceiver();
        }
        return message.getSender();
    }

    private String formatMessageTime(java.time.LocalDateTime createdAt) {
        if (createdAt == null) {
            return "";
        }
        return createdAt.format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
    }

    private String firstNonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private Label createProfileTitle(String text) {
        Label label = createLabel(text, "profile-title");
        label.setWrapText(true);
        label.setMaxWidth(260);
        return label;
    }

    private Label createTopProfileName(String text) {
        Label label = createLabel(text, "top-profile-name");
        label.setMaxWidth(120);
        label.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        return label;
    }

    private StackPane iconBox(Icon icon) {
        StackPane box = new StackPane(createIcon(icon));
        box.getStyleClass().add("row-icon");
        return box;
    }

    private String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(parts[0].length(), 2)).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
    }

    private void addEqualColumns(GridPane grid, int count) {
        for (int i = 0; i < count; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / count);
            column.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(column);
        }
    }

    private void attachHover(Node node, double scale, double translateY) {
        node.setOnMouseEntered(event -> {
            ScaleTransition scaleTransition = new ScaleTransition(HOVER_ANIMATION, node);
            scaleTransition.setToX(scale);
            scaleTransition.setToY(scale);
            TranslateTransition translateTransition = new TranslateTransition(HOVER_ANIMATION, node);
            translateTransition.setToY(translateY);
            new ParallelTransition(scaleTransition, translateTransition).play();
        });

        node.setOnMouseExited(event -> {
            ScaleTransition scaleTransition = new ScaleTransition(HOVER_ANIMATION, node);
            scaleTransition.setToX(1);
            scaleTransition.setToY(1);
            TranslateTransition translateTransition = new TranslateTransition(HOVER_ANIMATION, node);
            translateTransition.setToY(0);
            new ParallelTransition(scaleTransition, translateTransition).play();
        });
    }

    private Node createIcon(Icon icon) {
        StackPane wrapper = new StackPane();
        wrapper.getStyleClass().add("icon-wrapper");

        SVGPath path = new SVGPath();
        path.setContent(iconPath(icon));
        path.getStyleClass().add("icon-path");
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        path.setScaleX(0.72);
        path.setScaleY(0.72);

        wrapper.getChildren().add(path);
        return wrapper;
    }

    private String iconPath(Icon icon) {
        return switch (icon) {
            case DASHBOARD -> "M3 3H10V10H3Z M14 3H21V10H14Z M3 14H10V21H3Z M14 14H21V21H14Z";
            case INBOX -> "M4 6H20V18H4Z M4 7L12 13L20 7";
            case SEARCH -> "M10.5 18A7.5 7.5 0 1 1 10.5 3A7.5 7.5 0 0 1 10.5 18 M16 16L21 21";
            case DOCUMENT -> "M6 3H15L20 8V21H6Z M15 3V8H20 M9 13H17 M9 17H15";
            case BRIEFCASE -> "M5 7H19V20H5Z M9 7V5H15V7 M5 12H19";
            case USERS -> "M8 11C10.2 11 12 9.2 12 7C12 4.8 10.2 3 8 3C5.8 3 4 4.8 4 7C4 9.2 5.8 11 8 11 M16 11C18.2 11 20 9.2 20 7C20 4.8 18.2 3 16 3 M3 21C3 16.8 6.2 14 10 14C13.8 14 17 16.8 17 21 M14 15C17.8 15 21 17.4 21 21";
            case STATUS -> "M3 12H7L10 5L14 19L17 12H21";
            case USER -> "M12 11C14.2 11 16 9.2 16 7C16 4.8 14.2 3 12 3C9.8 3 8 4.8 8 7C8 9.2 9.8 11 12 11 M4 21C4 16.8 7.6 14 12 14C16.4 14 20 16.8 20 21";
            case BELL -> "M18 16V11A6 6 0 0 0 6 11V16L4 19H20Z M10 21H14";
            case SLIDERS -> "M4 7H10 M14 7H20 M12 5V9 M4 17H12 M16 17H20 M14 15V19";
            case LOGOUT -> "M10 5H5V19H10 M14 8L18 12L14 16 M8 12H18";
            case CHEVRON_DOWN -> "M7 10L12 15L17 10";
            case CHEVRON_LEFT -> "M15 6L9 12L15 18";
            case CHEVRON_RIGHT -> "M9 6L15 12L9 18";
            case SUN -> "M12 4V2 M12 22V20 M4.9 4.9L3.5 3.5 M20.5 20.5L19.1 19.1 M4 12H2 M22 12H20 M4.9 19.1L3.5 20.5 M20.5 3.5L19.1 4.9 M12 17C14.8 17 17 14.8 17 12C17 9.2 14.8 7 12 7C9.2 7 7 9.2 7 12C7 14.8 9.2 17 12 17";
            case MOON -> "M21 14.8C19.8 15.3 18.5 15.5 17.1 15.3C12.9 14.8 9.6 11.5 9.1 7.3C8.9 5.9 9.1 4.6 9.6 3.4C6.1 4.5 3.5 7.8 3.5 11.7C3.5 16.6 7.4 20.5 12.3 20.5C16.2 20.5 19.5 18 21 14.8";
            case SEND -> "M4 12L20 4L16 20L12 13L4 12Z";
        };
    }

    private enum DevPage {
        DASHBOARD("Dashboard", Icon.DASHBOARD),
        INBOX("Inbox", Icon.INBOX),
        SEARCH("Search", Icon.SEARCH),
        INTERNSHIPS("Internship offers", Icon.DOCUMENT),
        PROJECTS("Project offers", Icon.BRIEFCASE),
        FRIENDS("Contacts", Icon.USERS),
        STATUS("Status", Icon.STATUS),
        PROFILE("My Profile", Icon.USER),
        NOTIFICATIONS("Notifications", Icon.BELL),
        SETTINGS("Settings", Icon.SLIDERS),
        LOGOUT("Logout", Icon.LOGOUT);

        private final String menuTitle;
        private final Icon icon;

        DevPage(String menuTitle, Icon icon) {
            this.menuTitle = menuTitle;
            this.icon = icon;
        }
    }

    private enum Icon {
        DASHBOARD,
        INBOX,
        SEARCH,
        DOCUMENT,
        BRIEFCASE,
        USERS,
        STATUS,
        USER,
        BELL,
        SLIDERS,
        LOGOUT,
        CHEVRON_DOWN,
        CHEVRON_LEFT,
        CHEVRON_RIGHT,
        SUN,
        MOON,
        SEND
    }

    private static final class NavButton extends HBox {
        private final DevPage page;

        private NavButton(DevPage page) {
            this.page = page;
        }
    }
}

