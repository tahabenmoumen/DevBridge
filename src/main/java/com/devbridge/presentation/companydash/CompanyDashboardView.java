package com.devbridge.presentation.companydash;

import com.devbridge.metier.entities.OfferApplication;
import com.devbridge.metier.entities.OpportunityOffer;
import com.devbridge.metier.services.AuthService;
import com.devbridge.metier.services.ApplicationService;
import com.devbridge.metier.services.AtsCvAgent;
import com.devbridge.metier.services.AtsCvAnalysis;
import com.devbridge.metier.services.CompatibilityScore;
import com.devbridge.metier.services.OfferService;
import com.devbridge.metier.services.RecommendationService;
import com.devbridge.ui.DashboardI18n;
import com.devbridge.ui.NavigationHelper;
import com.devbridge.ui.UserSession;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CompanyDashboardView extends HBox {
    private static final Duration PAGE_ANIMATION = Duration.millis(240);
    private static final Duration HOVER_ANIMATION = Duration.millis(130);
    private static final Duration SIDEBAR_ANIMATION = Duration.millis(220);
    private static final double SIDEBAR_EXPANDED_WIDTH = 278;
    private static final double SIDEBAR_COLLAPSED_WIDTH = 96;
    private static final float PDF_PREVIEW_DPI = 120f;
    private static final String CUSTOM_CATEGORY = "Other / Custom";
    private static final String CUSTOM_INDUSTRY = "Other / Custom";
    private static final String[] OFFER_CATEGORIES = {
            "Software Engineering",
            "Frontend Web",
            "Backend API",
            "Full Stack",
            "Java / JavaFX",
            "Spring Boot",
            "Mobile Development",
            "Data Analysis",
            "Data Engineering",
            "Business Intelligence",
            "Power BI / Reporting",
            "Machine Learning / AI",
            "Database / SQL",
            "PostgreSQL",
            "Cloud / DevOps",
            "Cybersecurity",
            "QA Automation",
            "UI / UX Design",
            "Product Management",
            "Digital Marketing",
            CUSTOM_CATEGORY
    };
    private static final String[] COMPANY_INDUSTRIES = {
            "Software and IT services",
            "Technology consulting",
            "FinTech",
            "E-commerce",
            "EdTech",
            "HealthTech",
            "Data and analytics",
            "Business intelligence",
            "Cybersecurity",
            "Cloud and DevOps",
            "Telecommunications",
            "Banking and finance",
            "Marketing agency",
            "Design studio",
            "Manufacturing",
            "Logistics",
            "Retail",
            "Public sector",
            "Startup",
            CUSTOM_INDUSTRY
    };

    private final List<NavButton> navButtons = new ArrayList<>();
    private final List<Node> sidebarCollapsibleNodes = new ArrayList<>();
    private final AuthService authService = new AuthService();
    private final ApplicationService applicationService = new ApplicationService();
    private final OfferService offerService = new OfferService();
    private final RecommendationService recommendationService = new RecommendationService();
    private final AtsCvAgent atsCvAgent = new AtsCvAgent();
    private HBox shell;
    private VBox sidebar;
    private HBox sidebarBrand;
    private Button sidebarToggle;
    private StackPane contentHost;
    private StackPane topProfileAvatar;
    private boolean darkMode;
    private boolean sidebarCollapsed;

    public CompanyDashboardView() {
        this(false);
    }

    public CompanyDashboardView(boolean openProfileAfterSignup) {
        shell = this;
        shell.getStyleClass().add("app-shell");

        contentHost = new StackPane();
        contentHost.getStyleClass().add("content-host");
        HBox.setHgrow(contentHost, Priority.ALWAYS);

        shell.getChildren().addAll(createSidebar(), contentHost);
        getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/styles/company-dashboard.css")
        ).toExternalForm());

        navigate(openProfileAfterSignup ? "My Profile" : "Dashboard");
        if (openProfileAfterSignup) {
            Platform.runLater(this::showProfileCompletionAlert);
        }
    }

    private void showProfileCompletionAlert() {
        showFeedback(
                true,
                "Profile incomplete",
                UserSession.profileCompletionMessage()
        );
    }

    private void applyTheme() {
        shell.getStyleClass().remove("dark-mode");
        if (darkMode) {
            shell.getStyleClass().add("dark-mode");
        }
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
                createLabel("Company Workspace", "brand-subtitle")
        );
        sidebarCollapsibleNodes.add(brandCopy);
        HBox.setHgrow(brandCopy, Priority.ALWAYS);

        sidebarToggle = createSidebarToggle();
        sidebarBrand.getChildren().addAll(mark, brandCopy, sidebarToggle);

        VBox menu = new VBox(6);
        menu.getStyleClass().add("menu");
        menu.getChildren().addAll(
                createMenuTitle("Workspace"),
                createNavButton("Dashboard", Icon.DASHBOARD),
                createNavButton("Inbox", Icon.INBOX),
                createNavButton("Applicants", Icon.USERS),
                createNavButton("My Offers", Icon.DOCUMENT),
                createNavButton("Publish Project", Icon.BRIEFCASE),
                createNavButton("Publish Internship Offer", Icon.DOCUMENT),
                createMenuTitle("Account"),
                createNavButton("My Profile", Icon.USER),
                createNavButton("Settings", Icon.SLIDERS),
                createNavButton("Logout", Icon.LOGOUT)
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox account = new VBox(9);
        account.getStyleClass().add("account-card");
        account.getChildren().addAll(
                createLabel("Current company", "mini-label"),
                createLabel(currentUserName(), "account-name"),
                createStatusLine("Verified workspace"),
                createAccountProgress("Profile quality", "96%")
        );
        sidebarCollapsibleNodes.add(account);

        sidebar.getChildren().addAll(sidebarBrand, menu, spacer);
        return sidebar;
    }

    private Button createSidebarToggle() {
        Button button = new Button();
        button.getStyleClass().add("sidebar-toggle");
        button.setGraphic(createIcon(Icon.CHEVRON_LEFT));
        Tooltip.install(button, new Tooltip(t("Collapse sidebar")));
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

        double targetWidth = sidebarCollapsed ? SIDEBAR_COLLAPSED_WIDTH : SIDEBAR_EXPANDED_WIDTH;

        if (!sidebarCollapsed) {
            for (Node node : sidebarCollapsibleNodes) {
                node.setVisible(true);
                node.setManaged(true);
            }
        }

        sidebarBrand.setSpacing(sidebarCollapsed ? 6 : 12);

        Timeline animation = new Timeline(
                new KeyFrame(SIDEBAR_ANIMATION,
                        new KeyValue(sidebar.minWidthProperty(), targetWidth),
                        new KeyValue(sidebar.prefWidthProperty(), targetWidth),
                        new KeyValue(sidebar.maxWidthProperty(), targetWidth))
        );

        animation.setOnFinished(event -> {
            if (sidebarCollapsed) {
                for (Node node : sidebarCollapsibleNodes) {
                    node.setVisible(false);
                    node.setManaged(false);
                }
            }
            for (NavButton button : navButtons) {
                button.setAlignment(sidebarCollapsed ? Pos.CENTER : Pos.CENTER_LEFT);
                button.setSpacing(sidebarCollapsed ? 0 : 12);
            }
        });
        animation.play();

        sidebarToggle.setGraphic(createIcon(sidebarCollapsed ? Icon.CHEVRON_RIGHT : Icon.CHEVRON_LEFT));
        Tooltip.install(sidebarToggle, new Tooltip(t(sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar")));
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

    private NavButton createNavButton(String title, Icon icon) {
        NavButton item = new NavButton(title);
        item.getStyleClass().add("nav-button");
        item.setAlignment(Pos.CENTER_LEFT);
        item.setSpacing(12);
        Label text = createLabel(title, "nav-text");
        sidebarCollapsibleNodes.add(text);
        item.getChildren().addAll(createIcon(icon), text);
        item.setOnMouseClicked(event -> navigate(title));
        Tooltip.install(item, new Tooltip(t(title)));
        attachHover(item, 1.012, -1);
        navButtons.add(item);
        return item;
    }

    private void navigate(String title) {
        if ("Logout".equals(title)) {
            logout();
            return;
        }

        for (NavButton button : navButtons) {
            button.getStyleClass().remove("active");
            if (button.title.equals(title)) {
                button.getStyleClass().add("active");
            }
        }

        Node page = switch (title) {
            case "Inbox" -> createInboxPage();
            case "Applicants" -> createApplicantsPage();
            case "My Offers" -> createOffersPage();
            case "Publish Project" -> createProjectPage();
            case "Publish Internship Offer" -> createInternshipPage();
            case "My Profile" -> createProfilePage();
            case "Settings" -> createSettingsPage();
            case "Logout" -> createDashboardPage();
            default -> createDashboardPage();
        };

        if (contentHost.getChildren().isEmpty()) {
            contentHost.getChildren().setAll(page);
            playPageIn(page);
            return;
        }

        Node oldPage = contentHost.getChildren().get(0);
        FadeTransition fadeOut = new FadeTransition(Duration.millis(110), oldPage);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(event -> {
            contentHost.getChildren().setAll(page);
            playPageIn(page);
        });
        fadeOut.play();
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
                "Company Dashboard",
                "A professional command center for internships, project collaboration, and developer hiring."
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
        Label title = createLabel("Welcome, " + currentUserName(), "hero-title");
        Label text = createLabel(
                "Manage candidates, publish opportunities, and coordinate developer collaboration from one polished company workspace.",
                "hero-text"
        );
        text.setWrapText(true);

        HBox actions = new HBox(10);
        Button publishProject = createButton("Publish Project", "primary-button", Icon.BRIEFCASE);
        publishProject.setOnAction(event -> navigate("Publish Project"));
        Button publishInternship = createButton("Publish Internship", "secondary-button", Icon.DOCUMENT);
        publishInternship.setOnAction(event -> navigate("Publish Internship Offer"));
        actions.getChildren().addAll(publishProject, publishInternship);

        copy.getChildren().addAll(title, text, createHeroFacts(), actions);
        HBox.setHgrow(copy, Priority.ALWAYS);

        VBox score = new VBox(12);
        score.getStyleClass().addAll("surface", "score-card");
        Label description = createLabel("Strong profile, active offers, fast response time", "score-description");
        description.setWrapText(true);
        score.getChildren().addAll(
                createLabel("Hiring readiness", "score-label"),
                createLabel("94", "score-value"),
                description,
                createProgressRow("Profile", 246, "excellent"),
                createProgressRow("Response", 206, "good"),
                createProgressRow("Visibility", 226, "excellent")
        );

        hero.getChildren().addAll(copy, score);
        attachHover(copy, 1.004, -2);
        attachHover(score, 1.006, -2);
        return hero;
    }

    private HBox createHeroFacts() {
        HBox facts = new HBox(10);
        facts.getChildren().addAll(
                createFact("Applicants", String.valueOf(companyApplicationCount()), "teal"),
                createFact("Active offers", String.valueOf(companyActiveOfferCount()), "blue"),
                createFact("Drafts", String.valueOf(companyDraftCount()), "cyan")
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

        for (int i = 0; i < 4; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(25);
            column.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(column);
        }

        long applications = companyApplicationCount();
        long activeOffers = companyActiveOfferCount();
        long projects = companyPublishedProjectCount();
        long unread = companyUnreadApplicationCount();
        grid.add(createMetricCard(String.valueOf(applications), "Applicants", unread + " new", Icon.USERS), 0, 0);
        grid.add(createMetricCard(String.valueOf(activeOffers), "Active offers", companyDraftCount() + " drafts", Icon.DOCUMENT), 1, 0);
        grid.add(createMetricCard(String.valueOf(projects), "Projects", "Published", Icon.BRIEFCASE), 2, 0);
        grid.add(createMetricCard(String.valueOf(unread), "Notifications", "Unread", Icon.INBOX), 3, 0);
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
        top.getChildren().addAll(iconBox, spacer, createLabel(trend, "trend-badge"));

        Label updated = createLabel("Updated now", "metric-footnote");
        card.getChildren().addAll(top, createLabel(value, "metric-value"), createLabel(label, "metric-label"), createSparkline(), updated);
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

    private VBox createApplicantsTable() {
        VBox table = new VBox();
        table.getStyleClass().add("table");
        table.getChildren().addAll(
                createTableHeader("Candidate", "Role", "Score", "Stage", "Action"),
                createApplicantRow("Sarah Benali", "JavaFX Developer", "92%", "New"),
                createApplicantRow("Omar Haddad", "Full Stack Intern", "88%", "Screening"),
                createApplicantRow("Lina Mansouri", "UI Engineering Intern", "84%", "Interview")
        );
        return table;
    }

    private HBox createApplicantRow(String name, String role, String score, String stage) {
        HBox row = createTableRow();

        HBox candidate = new HBox(10);
        candidate.setAlignment(Pos.CENTER_LEFT);
        candidate.setPrefWidth(170);
        candidate.getChildren().addAll(createAvatar(initials(name)), new VBox(3,
                createLabel(name, "row-title"),
                createLabel("Applied recently", "row-subtitle")
        ));

        Label roleLabel = tableText(role, 125);
        Label scoreBadge = badge(score, "score-badge", 56);
        Label stageBadge = badge(stage, "stage-badge", 80);
        Button review = createButton("Review", "ghost-button", Icon.USERS);

        row.getChildren().addAll(candidate, roleLabel, scoreBadge, stageBadge, review);
        return row;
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
        fill.setPrefWidth(156);
        fill.setMaxWidth(156);
        track.getChildren().add(fill);
        box.getChildren().addAll(line, track);
        return box;
    }

    private VBox createPostsTable() {
        VBox table = new VBox();
        table.getStyleClass().add("table");
        table.getChildren().add(createTableHeader("Opportunity", "Type", "Pipeline", "Status", "Actions"));

        try {
            List<OpportunityOffer> offers = offerService.listCompanyOffers(UserSession.getUserId());
            if (offers.isEmpty()) {
                table.getChildren().add(createEmptyPostRow("No offers published yet"));
            } else {
                for (OpportunityOffer offer : offers) {
                    table.getChildren().add(createPostRow(offer));
                }
            }
        } catch (RuntimeException e) {
            table.getChildren().add(createEmptyPostRow("Could not load offers from the database"));
        }
        return table;
    }

    private HBox createPostRow(OpportunityOffer offer) {
        HBox row = createTableRow();

        HBox opportunity = new HBox(10);
        opportunity.setAlignment(Pos.CENTER_LEFT);
        opportunity.setPrefWidth(170);
        StackPane icon = new StackPane(createIcon(offer.isInternship() ? Icon.DOCUMENT : Icon.BRIEFCASE));
        icon.getStyleClass().add("row-icon");
        opportunity.getChildren().addAll(icon, createLabel(offer.getTitle(), "row-title"));

        long applicants = offer.getId() == null ? 0 : applicationService.countOfferApplications(offer.getId());
        Button details = createButton("View description", "ghost-button", Icon.CHEVRON_RIGHT);
        details.setMinWidth(154);
        details.setPrefWidth(154);
        details.setOnAction(event -> openCompanyOfferDetails(offer));
        Button edit = createButton("Edit publication", "secondary-button", Icon.SLIDERS);
        edit.setMinWidth(168);
        edit.setPrefWidth(168);
        edit.setOnAction(event -> openEditOfferPage(offer));
        Button delete = createButton("Delete", "ghost-button", Icon.X);
        delete.setMinWidth(112);
        delete.setPrefWidth(112);
        delete.setOnAction(event -> deleteOffer(offer));

        Button action = offer.isPublished()
                ? createButton("Close", "ghost-button", Icon.DOCUMENT)
                : createButton("Republish", "secondary-button", Icon.BRIEFCASE);
        action.setMinWidth(132);
        action.setPrefWidth(132);
        if (offer.isPublished()) {
            action.setOnAction(event -> closeOffer(offer));
        } else {
            action.setOnAction(event -> republishOffer(offer));
        }
        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);
        HBox actions = new HBox(8, details, edit, actionSpacer, action, delete);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setMinWidth(610);
        actions.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(actions, Priority.ALWAYS);

        row.getChildren().addAll(
                opportunity,
                tableText(offer.displayType(), 70),
                tableText(applicants + (applicants == 1 ? " applicant" : " applicants"), 88),
                badge(offer.displayStatus(), "stage-badge", 78),
                actions
        );
        return row;
    }

    private HBox createPostRow(String title, String type, String pipeline, String status) {
        HBox row = createTableRow();

        HBox opportunity = new HBox(10);
        opportunity.setAlignment(Pos.CENTER_LEFT);
        opportunity.setPrefWidth(180);
        StackPane icon = new StackPane(createIcon("Internship".equals(type) ? Icon.DOCUMENT : Icon.BRIEFCASE));
        icon.getStyleClass().add("row-icon");
        opportunity.getChildren().addAll(icon, createLabel(title, "row-title"));

        row.getChildren().addAll(
                opportunity,
                tableText(type, 78),
                tableText(pipeline, 96),
                badge(formatStatus(status), "stage-badge", 86)
        );
        return row;
    }

    private HBox createEmptyPostRow(String message) {
        HBox row = createTableRow();
        Label text = tableText(message, 454);
        row.getChildren().add(text);
        return row;
    }

    private ScrollPane createOffersPage() {
        VBox page = createPage("My Offers", "Published offers, drafts, and closed opportunities for this company.");
        page.getChildren().add(createPanel("Company offers", createPostsTable()));
        return wrap(page);
    }

    private void openCompanyOfferDetails(OpportunityOffer offer) {
        VBox page = createPage(
                "Offer details",
                offer.getTitle() + " - " + offer.displayType() + " - " + offer.displayStatus()
        );

        VBox details = new VBox(14);
        details.getStyleClass().addAll("surface", "form-panel");
        long applicants = offer.getId() == null ? 0 : applicationService.countOfferApplications(offer.getId());
        details.getChildren().addAll(
                createSectionHeader(offer.getTitle(), offer.displayStatus()),
                createDetailRow("Type", offer.displayType()),
                createDetailRow("Category", offer.getCategory()),
                createDetailRow("Duration", offer.getDuration()),
                createDetailRow("Work mode", offer.getWorkMode()),
                createDetailRow("Applicants", String.valueOf(applicants)),
                createField("Description", createParagraph(offer.getDescription()))
        );

        Button back = createButton("Back to my offers", "secondary-button", Icon.CHEVRON_LEFT);
        back.setOnAction(event -> navigate("My Offers"));
        Button edit = createButton("Edit publication", "secondary-button", Icon.SLIDERS);
        edit.setOnAction(event -> openEditOfferPage(offer));
        Button delete = createButton("Delete offer", "ghost-button", Icon.X);
        delete.setOnAction(event -> deleteOffer(offer));
        Button publication = offer.isPublished()
                ? createButton("Close offer", "ghost-button", Icon.DOCUMENT)
                : createButton("Republish offer", "primary-button", Icon.BRIEFCASE);
        publication.setOnAction(event -> {
            if (offer.isPublished()) {
                closeOffer(offer);
            } else {
                republishOffer(offer);
            }
        });
        HBox actions = new HBox(10, back, edit, publication, delete);
        actions.setAlignment(Pos.CENTER_RIGHT);
        details.getChildren().add(actions);

        page.getChildren().add(details);
        contentHost.getChildren().setAll(wrap(page));
        playPageIn(contentHost.getChildren().get(0));
    }

    private HBox createTableHeader(String first, String second, String third, String fourth, String fifth) {
        HBox header = new HBox(14);
        header.getStyleClass().add("table-header");
        header.setAlignment(Pos.CENTER_LEFT);
        Label firstHeading = tableHeading(first, first.equals("Opportunity") ? 170 : 170);
        Label secondHeading = tableHeading(second, first.equals("Opportunity") ? 70 : 125);
        Label thirdHeading = tableHeading(third, first.equals("Opportunity") ? 88 : 56);
        Label fourthHeading = tableHeading(fourth, first.equals("Opportunity") ? 78 : 80);
        Label fifthHeading = tableHeading(fifth, first.equals("Opportunity") ? 490 : 238);
        if (first.equals("Opportunity")) {
            fifthHeading.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(fifthHeading, Priority.ALWAYS);
        }
        header.getChildren().addAll(firstHeading, secondHeading, thirdHeading, fourthHeading, fifthHeading);
        return header;
    }

    private HBox createTableRow() {
        HBox row = new HBox(14);
        row.getStyleClass().add("table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMaxWidth(Double.MAX_VALUE);
        attachHover(row, 1.003, -1);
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
        return label;
    }

    private Label badge(String text, String styleClass, double width) {
        Label label = createLabel(text, styleClass);
        label.setPrefWidth(width);
        return label;
    }

    private String formatStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Open";
        }
        return status.substring(0, 1).toUpperCase() + status.substring(1).toLowerCase();
    }

    private VBox createQuickActions() {
        VBox box = new VBox(10);
        Button project = createWideAction("Publish project", "Create a structured project brief.", Icon.BRIEFCASE);
        project.setOnAction(event -> navigate("Publish Project"));
        Button internship = createWideAction("Publish internship", "Open a polished internship offer.", Icon.DOCUMENT);
        internship.setOnAction(event -> navigate("Publish Internship Offer"));
        box.getChildren().addAll(project, internship);
        return box;
    }

    private Button createWideAction(String title, String subtitle, Icon icon) {
        Button button = new Button();
        button.getStyleClass().add("wide-action");
        button.setMaxWidth(Double.MAX_VALUE);

        HBox content = new HBox(12);
        content.setAlignment(Pos.CENTER_LEFT);
        StackPane iconBox = new StackPane(createIcon(icon));
        iconBox.getStyleClass().add("action-icon");
        VBox text = new VBox(3, createLabel(title, "action-title"), createLabel(subtitle, "action-subtitle"));
        content.getChildren().addAll(iconBox, text);
        button.setGraphic(content);
        attachHover(button, 1.012, -2);
        return button;
    }

    private VBox createNotifications() {
        VBox list = new VBox(10);
        list.getChildren().addAll(
                createNotice("New shortlist", "6 recommended developers are ready for review."),
                createNotice("Interview reminder", "Two candidates are scheduled tomorrow."),
                createNotice("Offer performance", "Backend internship gained 14 views today.")
        );
        return list;
    }

    private HBox createNotice(String title, String text) {
        HBox row = new HBox(10);
        row.getStyleClass().add("notice-row");
        row.setAlignment(Pos.TOP_LEFT);
        row.getChildren().addAll(createDot(), new VBox(3, createLabel(title, "row-title"), createParagraph(text)));
        attachHover(row, 1.004, -1);
        return row;
    }

    private VBox createHealthPanel() {
        VBox box = new VBox(11);
        box.getChildren().addAll(
                createHealthMetric("Visibility", "94", "Strong"),
                createHealthMetric("Response speed", "2.4d", "Fast"),
                createHealthMetric("Profile quality", "A", "Complete")
        );
        return box;
    }

    private HBox createHealthMetric(String label, String value, String caption) {
        HBox row = new HBox(12);
        row.getStyleClass().add("health-row");
        row.setAlignment(Pos.CENTER_LEFT);
        VBox copy = new VBox(3, createLabel(label, "health-label"), createLabel(caption, "row-subtitle"));
        HBox.setHgrow(copy, Priority.ALWAYS);
        row.getChildren().addAll(copy, createLabel(value, "health-value"));
        return row;
    }

    private ScrollPane createInboxPage() {
        VBox page = createPage("Inbox", "Communication messages from developers after company decisions.");
        page.getChildren().add(createPanel("Candidate messages", createCompanyNotificationList()));
        return wrap(page);
    }

    private VBox createCompanyNotificationList() {
        VBox list = new VBox(10);
        try {
            List<OfferApplication> applications = applicationService.listCompanyApplications(UserSession.getUserId());
            boolean hasMessages = false;
            for (OfferApplication application : applications) {
                if ((application.getDeveloperMessage() != null && !application.getDeveloperMessage().isBlank())
                        || (application.getCvReference() != null && !application.getCvReference().isBlank())) {
                    list.getChildren().add(createApplicationNotice(application));
                    hasMessages = true;
                }
            }
            if (!hasMessages) {
                list.getChildren().add(createNotice("No messages yet", "Developer replies and resume messages will appear here."));
            }
        } catch (RuntimeException e) {
            list.getChildren().add(createNotice("Database unavailable", "Could not load candidate messages."));
        }
        return list;
    }

    private HBox createApplicationNotice(OfferApplication application) {
        HBox row = new HBox(12);
        row.getStyleClass().add("notice-row");
        row.setAlignment(Pos.CENTER_LEFT);

        String developerName = application.getDeveloper().getDisplayName();
        String preview = firstNonBlank(application.getDeveloperMessage(), "PDF resume attached: " + pdfFileName(application.getCvReference()));
        VBox copy = new VBox(3,
                createLabel(developerName, "row-title"),
                createParagraph(preview)
        );
        HBox.setHgrow(copy, Priority.ALWAYS);

        Label status = badge(application.isCompanyViewed() ? application.displayStatus() : "New", "stage-badge", 86);
        Button review = createButton("Details", "ghost-button", Icon.USERS);
        review.setOnAction(event -> openApplicationDetails(application));
        row.getChildren().addAll(createAvatar(initials(developerName)), copy, status, review);
        attachHover(row, 1.004, -1);
        return row;
    }

    private VBox createConversationPreview() {
        VBox preview = new VBox(16);
        preview.getStyleClass().addAll("surface", "conversation-preview");
        preview.setPrefWidth(410);

        HBox header = new HBox(12);
        header.getStyleClass().add("preview-header");
        header.setAlignment(Pos.CENTER_LEFT);
        VBox contact = new VBox(4,
                createLabel("Sarah Benali", "preview-title"),
                createLabel("JavaFX Developer Applicant", "preview-subtitle")
        );
        HBox.setHgrow(contact, Priority.ALWAYS);
        header.getChildren().addAll(createAvatar("SB"), contact, badge("Unread", "score-badge", 76));

        VBox message = new VBox(9);
        message.getStyleClass().add("preview-message");
        message.getChildren().addAll(
                createLabel("Latest message", "preview-section-title"),
                createParagraph("Hello, I am interested in the dashboard modernization internship. I attached my portfolio and can share a polished JavaFX prototype before the technical interview.")
        );

        VBox details = new VBox(9);
        details.getChildren().addAll(
                createLabel("Applicant details", "preview-section-title"),
                createDetailRow("Applied to", "Backend Platform Internship"),
                createDetailRow("Availability", "Can start next week"),
                createDetailRow("Match score", "92%")
        );

        TextArea replyArea = new TextArea();
        replyArea.getStyleClass().addAll("premium-text-area");
        replyArea.setPromptText(t("Write your response here..."));
        replyArea.setWrapText(true);
        replyArea.setPrefRowCount(4);

        Label sendStatus = createLabel("", "row-subtitle");

        Button sendButton = createButton("Send message", "primary-button", Icon.INBOX);
        sendButton.setOnAction(event -> {
            if (!replyArea.getText().isBlank()) {
                sendStatus.setText("Message sent.");
                replyArea.clear();
            } else {
                sendStatus.setText("Please type a message before sending.");
            }
        });

        HBox sendRow = new HBox(10, sendButton, sendStatus);
        sendRow.setAlignment(Pos.CENTER_RIGHT);

        preview.getChildren().addAll(
                createSectionHeader("Conversation preview", ""),
                header,
                new Separator(),
                message,
                details,
                replyArea,
                sendRow
        );
        return preview;
    }

    private HBox createDetailRow(String label, String value) {
        HBox row = new HBox(10);
        row.getStyleClass().add("preview-detail-row");
        row.setAlignment(Pos.CENTER_LEFT);
        Label name = createLabel(label, "preview-detail-label");
        name.setPrefWidth(96);
        Label detail = createLabel(value, "preview-detail-value");
        HBox.setHgrow(detail, Priority.ALWAYS);
        row.getChildren().addAll(name, detail);
        return row;
    }

    private HBox createCompatibilityRow(CompatibilityScore compatibility) {
        HBox row = new HBox(10);
        row.getStyleClass().add("preview-detail-row");
        row.setAlignment(Pos.CENTER_LEFT);
        Label name = createLabel("Compatibility", "preview-detail-label");
        name.setPrefWidth(96);
        row.getChildren().addAll(name, compatibilityBadge(compatibility, 150));
        return row;
    }

    private Label compatibilityBadge(CompatibilityScore compatibility, double width) {
        Label label = createLabel(compatibility.displayScore(), "compatibility-badge");
        label.getStyleClass().add(compatibilityStyle(compatibility.score()));
        label.setPrefWidth(width);
        label.setMinWidth(width);
        return label;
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

    private HBox createPdfAttachment(String reference) {
        HBox card = new HBox(12);
        card.getStyleClass().add("notice-row");
        card.setAlignment(Pos.CENTER_LEFT);

        StackPane icon = new StackPane(createIcon(Icon.DOCUMENT));
        icon.getStyleClass().add("row-icon");
        VBox copy = new VBox(3,
                createLabel(pdfFileName(reference), "row-title"),
                createLabel("PDF resume attached", "row-subtitle")
        );
        HBox.setHgrow(copy, Priority.ALWAYS);

        Button view = createButton("View PDF", "primary-button", Icon.DOCUMENT);
        view.setOnAction(event -> openPdfPreviewDialog(reference));
        card.getChildren().addAll(icon, copy, view);
        return card;
    }

    private VBox createAtsAnalysisCard(OfferApplication application) {
        AtsCvAnalysis analysis = atsCvAgent.analyze(application.getCvReference(), application.getOffer());
        VBox card = new VBox(10);
        card.getStyleClass().add("pipeline-card");

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        StackPane icon = new StackPane(createIcon(Icon.SPARK));
        icon.getStyleClass().add("row-icon");
        Label title = createLabel("ATS CV Agent", "row-title");
        HBox.setHgrow(title, Priority.ALWAYS);
        header.getChildren().addAll(icon, title, compatibilityBadge(
                new CompatibilityScore(analysis.score(), analysis.summary()), 82
        ));

        card.getChildren().addAll(
                header,
                createNotice("ATS recommendation", analysis.recommendation() + " - " + analysis.recommendationReason()),
                createParagraph(analysis.summary()),
                createAtsList("Offer requirements checked", analysis.offerRequirements(), "No clear offer requirements detected."),
                createAtsList("Matched in this CV", analysis.matchedRequirements(), "No offer requirement clearly found in this CV."),
                createAtsList("Missing for this offer", analysis.missingRequirements(), "No important offer requirement missing."),
                createAtsList("Detected skills", analysis.detectedSkills(), "No explicit skills detected."),
                createAtsList("Strengths", analysis.strengths(), "No clear strengths detected."),
                createAtsList("Risks / missing points", analysis.risks(), "No major risk detected.")
        );
        return card;
    }

    private VBox createAtsList(String title, List<String> values, String fallback) {
        VBox list = new VBox(6);
        list.getChildren().add(createLabel(title, "preview-section-title"));
        List<String> displayValues = values == null || values.isEmpty() ? List.of(fallback) : values;
        for (String value : displayValues.stream().limit(5).toList()) {
            list.getChildren().add(createNotice("ATS", value));
        }
        return list;
    }

    private VBox createPdfPreview(String reference) {
        VBox preview = new VBox(14);
        preview.getStyleClass().add("pdf-preview");

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        StackPane icon = new StackPane(createIcon(Icon.DOCUMENT));
        icon.getStyleClass().add("row-icon");
        VBox copy = new VBox(3,
                createLabel(pdfFileName(reference), "row-title"),
                createLabel("PDF resume preview", "row-subtitle")
        );
        HBox.setHgrow(copy, Priority.ALWAYS);
        header.getChildren().addAll(icon, copy);
        preview.getChildren().add(header);

        try (PDDocument document = loadPdfDocument(reference)) {
            PDFRenderer renderer = new PDFRenderer(document);
            for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
                ImageView page = new ImageView(toFxImage(renderer.renderImageWithDPI(pageIndex, PDF_PREVIEW_DPI)));
                page.getStyleClass().add("pdf-page");
                page.setPreserveRatio(true);
                page.setSmooth(true);
                page.setFitWidth(720);
                preview.getChildren().add(page);
            }
        } catch (Exception e) {
            VBox fallback = new VBox(8,
                    createLabel("PDF preview unavailable", "row-title"),
                    createParagraph("The resume PDF could not be rendered inside the company workspace.")
            );
            fallback.getStyleClass().add("notice-row");
            preview.getChildren().add(fallback);
        }

        return preview;
    }

    private void openPdfPreviewDialog(String reference) {
        javafx.scene.control.Dialog<Void> dialog = new javafx.scene.control.Dialog<>();
        dialog.setTitle("Resume PDF");
        dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/styles/company-dashboard.css")
        ).toExternalForm());

        ScrollPane scrollPane = new ScrollPane(createPdfPreview(reference));
        scrollPane.getStyleClass().add("page-scroll");
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPrefViewportWidth(860);
        scrollPane.setPrefViewportHeight(640);

        dialog.getDialogPane().setContent(scrollPane);
        dialog.showAndWait();
    }

    private PDDocument loadPdfDocument(String reference) throws Exception {
        URI uri = toPdfUri(reference);
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            return PDDocument.load(Paths.get(uri).toFile());
        }
        try (InputStream inputStream = uri.toURL().openStream()) {
            return PDDocument.load(inputStream);
        }
    }

    private WritableImage toFxImage(BufferedImage bufferedImage) {
        WritableImage image = new WritableImage(bufferedImage.getWidth(), bufferedImage.getHeight());
        for (int y = 0; y < bufferedImage.getHeight(); y++) {
            for (int x = 0; x < bufferedImage.getWidth(); x++) {
                image.getPixelWriter().setArgb(x, y, bufferedImage.getRGB(x, y));
            }
        }
        return image;
    }

    private URI toPdfUri(String reference) throws Exception {
        String clean = reference == null ? "" : reference.trim();
        if (clean.startsWith("file:") || clean.startsWith("http://") || clean.startsWith("https://")) {
            return URI.create(clean);
        }
        return Paths.get(clean).toUri();
    }

    private String pdfFileName(String reference) {
        try {
            URI uri = toPdfUri(reference);
            Path path = "file".equalsIgnoreCase(uri.getScheme()) ? Paths.get(uri) : Path.of(uri.getPath());
            Path name = path.getFileName();
            return name == null ? "Resume.pdf" : name.toString();
        } catch (Exception e) {
            return "Resume.pdf";
        }
    }

    private HBox createMessage(String sender, String message, String status, boolean selected) {
        HBox card = new HBox(12);
        card.getStyleClass().addAll("surface", "message-row");
        if (selected) {
            card.getStyleClass().add("selected");
        }
        card.setAlignment(Pos.CENTER_LEFT);
        VBox copy = new VBox(4, createLabel(sender, "row-title"), createLabel(message, "row-subtitle"));
        HBox.setHgrow(copy, Priority.ALWAYS);
        card.getChildren().addAll(createAvatar(initials(sender)), copy, badge(status, "stage-badge", 116));
        attachHover(card, 1.006, -2);
        return card;
    }

    private ScrollPane createApplicantsPage() {
        VBox page = createPage("Applicants", "People who applied to company internships and projects.");
        VBox filtersPanel = new VBox(14);
        filtersPanel.getStyleClass().addAll("surface", "form-panel");
        ComboBox<String> statusFilter = createCombo("All statuses", "Pending", "Reviewed", "Under review", "Accepted", "Rejected");
        ComboBox<String> scoreFilter = createCombo("Any score", "60%+", "80%+");
        TextField keywords = createInput("");
        keywords.setPromptText(t("Search candidate or offer..."));
        Button applyFilters = createButton("Apply filters", "primary-button", Icon.USERS);

        GridPane filters = new GridPane();
        filters.setHgap(14);
        filters.setVgap(14);
        addEqualColumns(filters, 4);
        filters.add(createField("Status", statusFilter), 0, 0);
        filters.add(createField("Compatibility", scoreFilter), 1, 0);
        filters.add(createField("Keywords", keywords), 2, 0);
        filters.add(applyFilters, 3, 0);

        GridPane columns = new GridPane();
        columns.setHgap(16);
        addEqualColumns(columns, 2);

        List<OfferApplication> applications = loadCompanyApplications();
        columns.add(createApplicationTypeColumn("Internship applicants", OpportunityOffer.TYPE_INTERNSHIP, applications), 0, 0);
        columns.add(createApplicationTypeColumn("Project applicants", OpportunityOffer.TYPE_PROJECT, applications), 1, 0);
        applyFilters.setOnAction(event -> {
            List<OfferApplication> filtered = filterApplications(applications, statusFilter.getValue(), scoreFilter.getValue(), keywords.getText());
            columns.getChildren().clear();
            columns.add(createApplicationTypeColumn("Internship applicants", OpportunityOffer.TYPE_INTERNSHIP, filtered), 0, 0);
            columns.add(createApplicationTypeColumn("Project applicants", OpportunityOffer.TYPE_PROJECT, filtered), 1, 0);
        });

        filtersPanel.getChildren().addAll(createSectionHeader("Applicant filters", ""), filters);
        page.getChildren().addAll(filtersPanel, columns);
        return wrap(page);
    }

    private List<OfferApplication> filterApplications(List<OfferApplication> applications, String status, String scoreFilter, String keywords) {
        String query = keywords == null ? "" : keywords.trim().toLowerCase();
        int minScore = "80%+".equals(scoreFilter) ? 80 : "60%+".equals(scoreFilter) ? 60 : 0;
        return applications.stream()
                .filter(application -> "All statuses".equals(status) || application.displayStatus().equals(status))
                .filter(application -> applicationCompatibility(application).score() >= minScore)
                .filter(application -> query.isBlank()
                        || (application.getDeveloper().getDisplayName() + " "
                        + firstNonBlank(application.getDeveloper().profileTitle(), "") + " "
                        + application.getOffer().getTitle())
                        .toLowerCase().contains(query))
                .toList();
    }

    private List<OfferApplication> loadCompanyApplications() {
        try {
            return applicationService.listCompanyApplications(UserSession.getUserId());
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private VBox createApplicationTypeColumn(String title, String offerType, List<OfferApplication> applications) {
        VBox column = new VBox(12);
        column.getStyleClass().addAll("surface", "pipeline-column");
        long count = applications.stream()
                .filter(application -> offerType.equals(application.getOffer().getOfferType()))
                .count();
        column.getChildren().add(createSectionHeader(title, String.valueOf(count)));
        if (count == 0) {
            column.getChildren().add(createNotice("No applicants", "Applications for this type will appear here."));
            return column;
        }
        for (OfferApplication application : applications) {
            if (offerType.equals(application.getOffer().getOfferType())) {
                column.getChildren().add(createCompanyApplicationCard(application));
            }
        }
        return column;
    }

    private VBox createCompanyApplicationCard(OfferApplication application) {
        String developerName = application.getDeveloper().getDisplayName();
        VBox card = new VBox(10);
        card.getStyleClass().add("pipeline-card");
        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        VBox copy = new VBox(3,
                createLabel(developerName, "row-title"),
                createLabel(firstNonBlank(application.getDeveloper().profileTitle(), "Developer applicant"), "row-subtitle")
        );
        HBox.setHgrow(copy, Priority.ALWAYS);
        CompatibilityScore compatibility = applicationCompatibility(application);
        top.getChildren().addAll(createAvatar(initials(developerName)), copy, compatibilityBadge(compatibility, 82));

        Label offer = createParagraph(application.getOffer().getTitle());
        Button details = createButton("View details", "ghost-button", Icon.USERS);
        details.setOnAction(event -> openApplicationDetails(application));
        card.getChildren().addAll(top, offer, badge(application.displayStatus(), "stage-badge", 138), details);
        attachHover(card, 1.006, -2);
        return card;
    }

    private void openApplicationDetails(OfferApplication application) {
        VBox page = createPage(
                "Applicant details",
                application.getDeveloper().getDisplayName() + " - " + application.getOffer().getTitle()
        );

        VBox details = new VBox(14);
        details.getStyleClass().addAll("surface", "form-panel");
        details.getChildren().addAll(
                createSectionHeader(application.getDeveloper().getDisplayName(), application.displayStatus()),
                createDetailRow("Offer", application.getOffer().getTitle()),
                createDetailRow("Type", application.getOffer().displayType()),
                createDetailRow("Profile", firstNonBlank(application.getDeveloper().profileTitle(), "Developer applicant")),
                createCompatibilityRow(applicationCompatibility(application)),
                createField("Why this score", createParagraph(applicationCompatibility(application).reason())),
                createDetailRow("Status", application.displayStatus()),
                createField("Timeline", createApplicationTimeline(application)),
                createField("Application message", createParagraph(firstNonBlank(application.getCoverLetter(), "No message provided.")))
        );

        if (application.getCompanyMessage() != null && !application.getCompanyMessage().isBlank()) {
            details.getChildren().add(createField("Company message", createParagraph(application.getCompanyMessage())));
        }
        if (application.getDeveloperMessage() != null && !application.getDeveloperMessage().isBlank()) {
            details.getChildren().add(createField("Developer reply", createParagraph(application.getDeveloperMessage())));
        }
        if (application.getCvReference() != null && !application.getCvReference().isBlank()) {
            details.getChildren().add(createField("Resume PDF", createPdfAttachment(application.getCvReference())));
            details.getChildren().add(createField("AI ATS analysis", createAtsAnalysisCard(application)));
        }

        details.getChildren().add(createApplicationDecisionActions(application));

        page.getChildren().add(details);
        contentHost.getChildren().setAll(wrap(page));
        playPageIn(contentHost.getChildren().get(0));
    }

    private HBox createApplicationDecisionActions(OfferApplication application) {
        Button back = createButton("Back to applicants", "secondary-button", Icon.CHEVRON_LEFT);
        back.setOnAction(event -> navigate("Applicants"));

        HBox actions = new HBox(10, back);
        actions.setAlignment(Pos.CENTER_RIGHT);

        if (OfferApplication.STATUS_ACCEPTED.equals(application.getStatus())
                || OfferApplication.STATUS_REJECTED.equals(application.getStatus())) {
            actions.getChildren().add(badge("Final decision: " + application.displayStatus(), "stage-badge", 190));
            return actions;
        }

        Button evaluation = createButton("Under review", "primary-button", Icon.USERS);
        evaluation.setOnAction(event -> updateApplicationDecision(application, OfferApplication.STATUS_EVALUATION));
        actions.getChildren().add(evaluation);

        if (OfferApplication.STATUS_EVALUATION.equals(application.getStatus())) {
            evaluation.setDisable(true);
            Button accept = createButton("Accept application", "secondary-button", Icon.CHECK);
            accept.setOnAction(event -> updateApplicationDecision(application, OfferApplication.STATUS_ACCEPTED));
            actions.getChildren().add(accept);
        }

        Button reject = createButton("Reject application", "ghost-button", Icon.X);
        reject.setOnAction(event -> updateApplicationDecision(application, OfferApplication.STATUS_REJECTED));
        actions.getChildren().add(reject);
        return actions;
    }

    private VBox createApplicationTimeline(OfferApplication application) {
        VBox timeline = new VBox(8);
        timeline.getChildren().add(createNotice("Applied", formatDate(application.getCreatedAt())));
        if (OfferApplication.STATUS_REVIEWED.equals(application.getStatus())
                || OfferApplication.STATUS_EVALUATION.equals(application.getStatus())
                || OfferApplication.STATUS_ACCEPTED.equals(application.getStatus())
                || OfferApplication.STATUS_REJECTED.equals(application.getStatus())) {
            timeline.getChildren().add(createNotice("Company reviewed", formatDate(application.getUpdatedAt())));
        }
        if (application.getCompanyMessage() != null && !application.getCompanyMessage().isBlank()) {
            timeline.getChildren().add(createNotice("CV requested", "Automatic message sent to developer"));
        }
        if (application.getCvReference() != null && !application.getCvReference().isBlank()) {
            timeline.getChildren().add(createNotice("Resume received", pdfFileName(application.getCvReference())));
        }
        if (OfferApplication.STATUS_ACCEPTED.equals(application.getStatus())
                || OfferApplication.STATUS_REJECTED.equals(application.getStatus())) {
            timeline.getChildren().add(createNotice("Final decision", application.displayStatus()));
        }
        return timeline;
    }

    private VBox createCompanyApplicationsTable() {
        VBox table = new VBox();
        table.getStyleClass().add("table");
        table.getChildren().add(createTableHeader("Candidate", "Offer", "Compatibility", "Type", "Action"));

        try {
            List<OfferApplication> applications = applicationService.listCompanyApplications(UserSession.getUserId());
            if (applications.isEmpty()) {
                table.getChildren().add(createEmptyPostRow("No applications yet"));
            } else {
                for (OfferApplication application : applications) {
                    table.getChildren().add(createCompanyApplicationRow(application));
                }
            }
        } catch (RuntimeException e) {
            table.getChildren().add(createEmptyPostRow("Could not load applications"));
        }
        return table;
    }

    private HBox createCompanyApplicationRow(OfferApplication application) {
        HBox row = createTableRow();
        String developerName = application.getDeveloper().getDisplayName();

        HBox candidate = new HBox(10);
        candidate.setAlignment(Pos.CENTER_LEFT);
        candidate.setPrefWidth(170);
        candidate.getChildren().addAll(createAvatar(initials(developerName)), new VBox(3,
                createLabel(developerName, "row-title"),
                createLabel(firstNonBlank(application.getDeveloper().profileTitle(), "Developer applicant"), "row-subtitle")
        ));

        Button review = createButton("Under review", "primary-button", Icon.USERS);
        review.setOnAction(event -> updateApplicationDecision(application, OfferApplication.STATUS_EVALUATION));
        if (OfferApplication.STATUS_EVALUATION.equals(application.getStatus())
                || OfferApplication.STATUS_ACCEPTED.equals(application.getStatus())
                || OfferApplication.STATUS_REJECTED.equals(application.getStatus())) {
            review.setDisable(true);
        }
        row.getChildren().addAll(
                candidate,
                tableText(application.getOffer().getTitle(), 125),
                compatibilityBadge(applicationCompatibility(application), 72),
                tableText(application.getOffer().displayType(), 80),
                review
        );
        return row;
    }

    private CompatibilityScore applicationCompatibility(OfferApplication application) {
        return recommendationService.calculateCompatibility(application.getDeveloper(), application.getOffer());
    }

    private void markApplicationViewed(OfferApplication application) {
        updateApplicationDecision(application, OfferApplication.STATUS_REVIEWED);
    }

    private void updateApplicationDecision(OfferApplication application, String status) {
        try {
            long applicationId = application.getId() == null ? 0 : application.getId();
            if (OfferApplication.STATUS_EVALUATION.equals(status)) {
                applicationService.moveToEvaluation(UserSession.getUserId(), applicationId);
                showFeedback(true, "Message sent", OfferApplication.DEFAULT_PRESELECTION_MESSAGE);
            } else if (OfferApplication.STATUS_ACCEPTED.equals(status)) {
                applicationService.accept(UserSession.getUserId(), applicationId);
                showFeedback(true, "Application accepted", "The candidate is marked as accepted.");
            } else if (OfferApplication.STATUS_REJECTED.equals(status)) {
                applicationService.reject(UserSession.getUserId(), applicationId);
                showFeedback(true, "Application rejected", "The candidate is marked as rejected.");
            } else {
                applicationService.markCompanyViewed(UserSession.getUserId(), applicationId);
            }
            navigate("Applicants");
        } catch (RuntimeException e) {
            showFeedback(false, "Action failed", e.getMessage() == null ? "Could not update application status." : e.getMessage());
        }
    }

    private VBox createApplicantColumn(String title, String count, List<String> names) {
        VBox column = new VBox(12);
        column.getStyleClass().addAll("surface", "pipeline-column");
        column.getChildren().add(createSectionHeader(title, count));
        for (String name : names) {
            column.getChildren().add(createPipelineCard(name));
        }
        return column;
    }

    private VBox createPipelineCard(String name) {
        VBox card = new VBox(8);
        card.getStyleClass().add("pipeline-card");
        card.getChildren().addAll(
                createLabel(name, "row-title"),
                createLabel("Strong portfolio and clear availability", "row-subtitle"),
                badge("Review", "stage-badge", 80)
        );
        attachHover(card, 1.012, -2);
        return card;
    }

    private ScrollPane createProjectPage() {
        return createFormPage(
                OpportunityOffer.TYPE_PROJECT,
                "Publish Project",
                "Create a structured collaboration project for developers.",
                "Project title",
                "Client analytics dashboard",
                "Publish project"
        );
    }

    private ScrollPane createInternshipPage() {
        return createFormPage(
                OpportunityOffer.TYPE_INTERNSHIP,
                "Publish Internship Offer",
                "Create a polished internship listing with clear expectations.",
                "Internship title",
                "Backend engineering internship",
                "Publish internship"
        );
    }

    private ScrollPane createFormPage(String offerType, String title, String subtitle,
                                      String titleLabel, String titleValue, String buttonText) {
        VBox page = createPage(title, subtitle);
        VBox form = new VBox(16);
        form.getStyleClass().addAll("surface", "form-panel");

        GridPane fields = new GridPane();
        fields.setHgap(14);
        fields.setVgap(14);
        addEqualColumns(fields, 2);
        TextField offerTitle = createInput(titleValue);
        ComboBox<String> category = createCategoryCombo();
        ComboBox<String> duration = createCombo("1 month", "2 months", "3 months", "6 months");
        ComboBox<String> workMode = createCombo("Remote", "Hybrid", "On-site");
        fields.add(createField(titleLabel, offerTitle), 0, 0);
        fields.add(createField("Category", category), 1, 0);
        fields.add(createField("Duration", duration), 0, 1);
        fields.add(createField("Work mode", workMode), 1, 1);

        TextArea description = new TextArea("Describe scope, deliverables, mentorship, timeline, and expected outcomes.");
        description.getStyleClass().add("premium-text-area");
        description.setPrefRowCount(7);

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button draftButton = createButton("Save draft", "secondary-button", Icon.DOCUMENT);
        Button publishButton = createButton(buttonText, "primary-button", Icon.BRIEFCASE);
        draftButton.setOnAction(event -> saveOfferDraft(
                offerType,
                offerTitle.getText(),
                selectedCategory(category),
                duration.getValue(),
                workMode.getValue(),
                description.getText()
        ));
        publishButton.setOnAction(event -> publishOffer(
                offerType,
                offerTitle.getText(),
                selectedCategory(category),
                duration.getValue(),
                workMode.getValue(),
                description.getText()
        ));
        footer.getChildren().addAll(
                draftButton,
                publishButton
        );

        form.getChildren().addAll(
                createLabel("Opportunity details", "section-title"),
                fields,
                createField("Description", description),
                footer
        );
        page.getChildren().add(form);
        return wrap(page);
    }

    private void openEditOfferPage(OpportunityOffer offer) {
        ScrollPane page = createEditOfferPage(offer);
        contentHost.getChildren().setAll(page);
        playPageIn(page);
    }

    private ScrollPane createEditOfferPage(OpportunityOffer offer) {
        VBox page = createPage(
                "Edit Offer",
                "Modify the offer details, save a draft, or publish the updated version."
        );
        VBox form = new VBox(16);
        form.getStyleClass().addAll("surface", "form-panel");

        GridPane fields = new GridPane();
        fields.setHgap(14);
        fields.setVgap(14);
        addEqualColumns(fields, 2);
        TextField offerTitle = createInput(offer.getTitle());
        ComboBox<String> category = createCategoryCombo();
        ComboBox<String> duration = createCombo("1 month", "2 months", "3 months", "6 months");
        ComboBox<String> workMode = createCombo("Remote", "Hybrid", "On-site");
        selectComboValue(category, offer.getCategory());
        selectComboValue(duration, offer.getDuration());
        selectComboValue(workMode, offer.getWorkMode());

        fields.add(createField("Offer title", offerTitle), 0, 0);
        fields.add(createField("Category", category), 1, 0);
        fields.add(createField("Duration", duration), 0, 1);
        fields.add(createField("Work mode", workMode), 1, 1);

        TextArea description = new TextArea(offer.getDescription());
        description.getStyleClass().add("premium-text-area");
        description.setPrefRowCount(7);

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button back = createButton("Cancel", "secondary-button", Icon.CHEVRON_LEFT);
        Button draftButton = createButton("Save as draft", "secondary-button", Icon.DOCUMENT);
        Button saveButton = createButton("Save changes", "secondary-button", Icon.SLIDERS);
        Button publishButton = createButton("Publish changes", "primary-button", Icon.BRIEFCASE);
        Button deleteButton = createButton("Delete offer", "ghost-button", Icon.X);
        back.setOnAction(event -> navigate("My Offers"));
        deleteButton.setOnAction(event -> deleteOffer(offer));
        draftButton.setOnAction(event -> updateOffer(
                offer,
                OpportunityOffer.STATUS_DRAFT,
                offerTitle.getText(),
                selectedCategory(category),
                duration.getValue(),
                workMode.getValue(),
                description.getText()
        ));
        saveButton.setOnAction(event -> updateOffer(
                offer,
                offer.getStatus(),
                offerTitle.getText(),
                selectedCategory(category),
                duration.getValue(),
                workMode.getValue(),
                description.getText()
        ));
        publishButton.setOnAction(event -> updateOffer(
                offer,
                OpportunityOffer.STATUS_PUBLISHED,
                offerTitle.getText(),
                selectedCategory(category),
                duration.getValue(),
                workMode.getValue(),
                description.getText()
        ));
        footer.getChildren().addAll(back, deleteButton, draftButton, saveButton, publishButton);

        form.getChildren().addAll(
                createSectionHeader("Offer details", offer.displayStatus()),
                fields,
                createField("Description", description),
                footer
        );
        page.getChildren().add(form);
        return wrap(page);
    }

    private void selectComboValue(ComboBox<String> combo, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (!combo.getItems().contains(value)) {
            combo.getItems().add(value);
        }
        combo.setValue(value);
    }

    private void publishOffer(String offerType, String title, String category, String duration,
                              String workMode, String description) {
        if (!confirmAction(
                "Confirm publication",
                "This offer will become visible to developers. Do you want to publish it now?"
        )) {
            return;
        }

        try {
            if (OpportunityOffer.TYPE_INTERNSHIP.equals(offerType)) {
                offerService.publishInternship(
                        UserSession.getUserId(),
                        title,
                        category,
                        duration,
                        workMode,
                        description
                );
            } else {
                offerService.publishProject(
                        UserSession.getUserId(),
                        title,
                        category,
                        duration,
                        workMode,
                        description
                );
            }
            showFeedback(true, "Publication successful", "The offer is published. Developers can now see it.");
            navigate("My Offers");
        } catch (RuntimeException e) {
            showFeedback(false, "Publication failed", e.getMessage() == null ? "Could not publish this offer." : e.getMessage());
        }
    }

    private void updateOffer(OpportunityOffer offer, String status, String title, String category,
                             String duration, String workMode, String description) {
        if (OpportunityOffer.STATUS_PUBLISHED.equals(status)
                && !confirmAction(
                "Confirm publication",
                "These offer details will be visible to developers. Do you want to publish this version?"
        )) {
            return;
        }

        try {
            offerService.updateOffer(
                    UserSession.getUserId(),
                    offer.getId() == null ? 0 : offer.getId(),
                    title,
                    category,
                    duration,
                    workMode,
                    description,
                    status
            );
            String message = OpportunityOffer.STATUS_DRAFT.equals(status)
                    ? "The offer was saved as a draft."
                    : OpportunityOffer.STATUS_PUBLISHED.equals(status)
                    ? "The offer is published with the updated details."
                    : "The offer details were updated.";
            showFeedback(true, "Offer updated", message);
            navigate("My Offers");
        } catch (RuntimeException e) {
            showFeedback(false, "Update failed", e.getMessage() == null ? "Could not update this offer." : e.getMessage());
        }
    }

    private void saveOfferDraft(String offerType, String title, String category, String duration,
                                String workMode, String description) {
        try {
            if (OpportunityOffer.TYPE_INTERNSHIP.equals(offerType)) {
                offerService.saveInternshipDraft(
                        UserSession.getUserId(),
                        title,
                        category,
                        duration,
                        workMode,
                        description
                );
            } else {
                offerService.saveProjectDraft(
                        UserSession.getUserId(),
                        title,
                        category,
                        duration,
                        workMode,
                        description
                );
            }
            showFeedback(true, "Draft saved", "The draft is saved and visible only to your company.");
            navigate("My Offers");
        } catch (RuntimeException e) {
            showFeedback(false, "Save failed", e.getMessage() == null ? "Could not save this draft." : e.getMessage());
        }
    }

    private void closeOffer(OpportunityOffer offer) {
        try {
            offerService.closeOffer(UserSession.getUserId(), offer.getId() == null ? 0 : offer.getId());
            showFeedback(true, "Offer closed", "Developers will no longer see it in published offers.");
            navigate("My Offers");
        } catch (RuntimeException e) {
            showFeedback(false, "Close failed", e.getMessage() == null ? "Could not close this offer." : e.getMessage());
        }
    }

    private void republishOffer(OpportunityOffer offer) {
        if (!confirmAction(
                "Confirm publication",
                "This offer will become visible to developers again. Do you want to publish it?"
        )) {
            return;
        }

        try {
            offerService.republishOffer(UserSession.getUserId(), offer.getId() == null ? 0 : offer.getId());
            showFeedback(true, "Offer republished", "The offer is visible to developers again.");
            navigate("My Offers");
        } catch (RuntimeException e) {
            showFeedback(false, "Republish failed", e.getMessage() == null ? "Could not republish this offer." : e.getMessage());
        }
    }

    private void deleteOffer(OpportunityOffer offer) {
        long applicants = offer.getId() == null ? 0 : applicationService.countOfferApplications(offer.getId());
        String message = applicants > 0
                ? "This will permanently delete the offer and " + applicants
                + (applicants == 1 ? " related application." : " related applications.")
                : "This will permanently delete this offer.";
        if (!confirmAction("Confirm deletion", message + " Do you want to continue?")) {
            return;
        }

        try {
            offerService.deleteOffer(UserSession.getUserId(), offer.getId() == null ? 0 : offer.getId());
            showFeedback(true, "Offer deleted", "The offer was removed from your company workspace.");
            navigate("My Offers");
        } catch (RuntimeException e) {
            showFeedback(false, "Delete failed", e.getMessage() == null ? "Could not delete this offer." : e.getMessage());
        }
    }

    private ScrollPane createProfilePage() {
        String displayName = currentUserName();
        String industry = clean(UserSession.getIndustry());
        String website = clean(UserSession.getWebsite());
        String about = clean(UserSession.getAbout());
        TextField nameField = createInput(displayName);
        ComboBox<String> industryField = createIndustryCombo(industry);
        TextField websiteField = createInput(website, "Example: https://your-company.com");
        TextArea aboutArea = createTextArea(about, "Example: We build business applications and mentor early-career developers through real projects.");
        Button updateButton = createButton("Update profile", "primary-button", Icon.USER);
        updateButton.setOnAction(event -> updateCompanyProfile(
                nameField.getText(),
                selectedIndustry(industryField),
                websiteField.getText(),
                aboutArea.getText()
        ));
        VBox page = createPage("My Profile", "Company identity visible to applicants and recommended developers.");
        HBox layout = new HBox(18);

        VBox profile = new VBox(14);
        profile.getStyleClass().addAll("surface", "profile-card");
        StackPane profileAvatar = createAvatar(initials(displayName));
        setAvatarSize(profileAvatar, 72);
        Region profileStatus = new Region();
        configureProfileStatus(profileStatus);
        profileAvatar.getChildren().add(profileStatus);
        StackPane.setAlignment(profileStatus, Pos.BOTTOM_RIGHT);
        applyProfileImage(profileAvatar, UserSession.getProfileImageUri(), profileStatus);

        Button photoButton = createButton("Add photo", "secondary-button", Icon.USER);
        photoButton.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select profile photo");
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
            );
            File file = chooser.showOpenDialog(photoButton.getScene() != null ? photoButton.getScene().getWindow() : null);
            if (file != null) {
                String imageUri = file.toURI().toString();
                UserSession.setProfileImageUri(imageUri);
                applyProfileImage(profileAvatar, imageUri, profileStatus);
                refreshTopProfileAvatar();
                try {
                    authService.updateProfileImage(UserSession.getUserId(), imageUri);
                } catch (RuntimeException ignored) {
                    // The selected picture should still show even if persistence fails.
                }
                photoButton.setText("Change photo");
            }
        });

        profile.getChildren().addAll(
                profileAvatar,
                createProfileTitle(displayName),
                createLabel("Technology and consulting company", "row-subtitle"),
                badge("Verified", "score-badge", 84),
                photoButton,
                createButton("Update profile", "primary-button", Icon.USER)
        );

        VBox details = new VBox(14);
        details.getStyleClass().addAll("surface", "form-panel");
        details.getChildren().addAll(
                createLabel("Public company information", "section-title"),
                createField("Company name", createInput(displayName)),
                createField("Industry", createInput("Software and IT services")),
                createField("Website", createInput("https://devbridge.example")),
                createField("About", createTextArea("We create business applications and mentor early-career developers through real collaboration."))
        );
        ((Label) profile.getChildren().get(2)).setText(firstNonBlank(industry, "Complete your industry"));
        ((Button) profile.getChildren().get(5)).setOnAction(event -> updateCompanyProfile(
                nameField.getText(),
                selectedIndustry(industryField),
                websiteField.getText(),
                aboutArea.getText()
        ));
        details.getChildren().setAll(
                createLabel("Public company information", "section-title"),
                createField("Company name", nameField),
                createField("Industry", industryField),
                createField("Website", websiteField),
                createField("About", aboutArea)
        );
        HBox.setHgrow(details, Priority.ALWAYS);
        layout.getChildren().addAll(profile, details);
        page.getChildren().add(layout);
        return wrap(page);
    }

    private ScrollPane createSettingsPage() {
        VBox page = createPage("Settings", "Workspace preferences for visibility, communication, and hiring workflow.");
        VBox settings = new VBox(10);
        settings.getStyleClass().addAll("surface", "form-panel");
        settings.getChildren().addAll(
                createThemeSettingRow(),
                createLanguageSettingRow(),
                createSettingRow("Email notifications", "Receive applicant and message updates instantly.", true),
                createSettingRow("Profile discoverability", "Allow recommended developers to see your public profile.", true),
                createSettingRow("Weekly hiring digest", "Send a weekly summary to the hiring team.", false),
                createSettingRow("Priority candidate alerts", "Highlight top matches for urgent offers.", true)
        );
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

    private HBox createThemeSettingRow() {
        HBox row = new HBox(12);
        row.getStyleClass().add("setting-row");
        row.setAlignment(Pos.CENTER_LEFT);
        VBox copy = new VBox(3,
                createLabel("Theme mode", "row-title"),
                createLabel("Switch between light and dark interface.", "row-subtitle")
        );
        HBox.setHgrow(copy, Priority.ALWAYS);
        ToggleButton toggle = createThemeToggle();
        row.getChildren().addAll(copy, toggle);
        return row;
    }

    private HBox createLanguageSettingRow() {
        HBox row = new HBox(12);
        row.getStyleClass().add("setting-row");
        row.setAlignment(Pos.CENTER_LEFT);
        VBox copy = new VBox(3,
                createLabel("Language", "row-title"),
                createLabel("The workspace interface is displayed in English.", "row-subtitle")
        );
        HBox.setHgrow(copy, Priority.ALWAYS);
        ComboBox<String> language = createCombo("English");
        language.setValue("English");
        language.setDisable(true);
        language.setPrefWidth(160);
        row.getChildren().addAll(copy, language);
        return row;
    }

    private void rebuildDashboard(String page) {
        navButtons.clear();
        sidebarCollapsibleNodes.clear();
        contentHost = new StackPane();
        contentHost.getStyleClass().add("content-host");
        HBox.setHgrow(contentHost, Priority.ALWAYS);
        shell.getChildren().setAll(createSidebar(), contentHost);
        navigate(page);
    }

    private ScrollPane createLogoutPage() {
        VBox page = createPage("Logout", "Static frontend preview for sign out.");
        VBox card = new VBox(15);
        card.getStyleClass().addAll("surface", "logout-card");
        card.getChildren().addAll(
                createLabel("End company workspace session", "hero-title"),
                createParagraph("This is a static JavaFX frontend, so logout is represented as a clean confirmation screen."),
                createButton("Logout", "primary-button", Icon.LOGOUT)
        );
        ((Button) card.getChildren().get(2)).setOnAction(event -> logout());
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
        search.setPromptText(t("Search workspace"));
        search.setPrefWidth(260);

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
                createLabel("Admin access", "top-profile-role")
        );
        HBox.setHgrow(identity, Priority.ALWAYS);

        Label badge = createLabel("Verified", "top-profile-badge");
        Node chevron = createIcon(Icon.CHEVRON_DOWN);
        chevron.getStyleClass().add("top-profile-chevron");

        HBox profile = new HBox(11, topProfileAvatar, identity, badge, chevron);
        profile.getStyleClass().add("top-profile");
        profile.setAlignment(Pos.CENTER_LEFT);
        profile.setOnMouseClicked(event -> navigate("My Profile"));
        attachHover(profile, 1.008, -1);
        return profile;
    }

    private String currentUserName() {
        String name = UserSession.getDisplayName();
        return name == null || name.isBlank() ? "Company" : name;
    }

    private long companyApplicationCount() {
        try {
            return applicationService.countCompanyApplications(UserSession.getUserId());
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private long companyUnreadApplicationCount() {
        try {
            return applicationService.countCompanyUnreadApplications(UserSession.getUserId());
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private long companyActiveOfferCount() {
        try {
            return offerService.countCompanyActiveOffers(UserSession.getUserId());
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private long companyDraftCount() {
        try {
            return offerService.countCompanyDrafts(UserSession.getUserId());
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private long companyPublishedProjectCount() {
        try {
            return offerService.countCompanyPublishedProjects(UserSession.getUserId());
        } catch (RuntimeException e) {
            return 0;
        }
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

    private void updateCompanyProfile(String displayName, String industry, String website, String about) {
        try {
            authService.updateCompanyProfile(
                    UserSession.getUserId(),
                    displayName,
                    industry,
                    website,
                    about
            );
            UserSession.updateCompanyProfile(displayName, industry, website, about);
            navigate("My Profile");
        } catch (RuntimeException e) {
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.ERROR,
                    "Could not update profile. Check the database connection."
            ).showAndWait();
        }
    }

    private boolean confirmAction(String title, String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION,
                message,
                javafx.scene.control.ButtonType.CANCEL,
                javafx.scene.control.ButtonType.OK
        );
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.getDialogPane().getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/styles/company-dashboard.css")
        ).toExternalForm());
        java.util.Optional<javafx.scene.control.ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == javafx.scene.control.ButtonType.OK;
    }

    private String formatDate(LocalDateTime value) {
        return value == null ? "Date not available" : value.format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
    }

    private void showFeedback(boolean success, String title, String message) {
        javafx.scene.control.Dialog<Void> dialog = new javafx.scene.control.Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.OK);
        dialog.getDialogPane().getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/styles/company-dashboard.css")
        ).toExternalForm());
        dialog.getDialogPane().getStyleClass().add("feedback-dialog");

        StackPane icon = new StackPane(createIcon(success ? Icon.CHECK : Icon.X));
        icon.getStyleClass().add(success ? "feedback-icon-success" : "feedback-icon-error");
        VBox copy = new VBox(5, createLabel(title, "feedback-title"), createParagraph(message));
        HBox content = new HBox(14, icon, copy);
        content.setAlignment(Pos.CENTER_LEFT);
        content.getStyleClass().add("feedback-content");
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private VBox createPanel(String title, Node content) {
        VBox panel = new VBox(13);
        panel.getStyleClass().add("panel");
        panel.getChildren().addAll(createSectionHeader(title, ""), content);
        return panel;
    }

    private HBox createSectionHeader(String title, String badge) {
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label titleLabel = createLabel(title, "section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().add(titleLabel);
        if (!badge.isBlank()) {
            header.getChildren().addAll(spacer, badge(badge, "stage-badge", 56));
        }
        return header;
    }

    private VBox createField(String label, Node control) {
        VBox field = new VBox(7, createLabel(label, "field-label"), control);
        field.getStyleClass().add("field");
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

    private ComboBox<String> createCategoryCombo() {
        ComboBox<String> combo = createCombo(OFFER_CATEGORIES);
        combo.setEditable(true);
        combo.setPromptText(t("Select or type a category"));
        combo.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (CUSTOM_CATEGORY.equals(newValue) && combo.getEditor().getText().isBlank()) {
                combo.getEditor().setText("");
                combo.setPromptText(t("Type your custom category"));
            }
        });
        return combo;
    }

    private String selectedCategory(ComboBox<String> category) {
        String editorText = category.getEditor() == null ? "" : category.getEditor().getText();
        String value = DashboardI18n.source(editorText == null || editorText.isBlank() ? category.getValue() : editorText);
        if (CUSTOM_CATEGORY.equals(value)) {
            return "";
        }
        return value == null ? "" : value.trim();
    }

    private ComboBox<String> createIndustryCombo(String currentValue) {
        ComboBox<String> combo = createCombo(COMPANY_INDUSTRIES);
        combo.setEditable(true);
        combo.setPromptText(t("Select or type an industry"));
        selectComboValue(combo, currentValue);
        if (currentValue == null || currentValue.isBlank()) {
            combo.setValue(null);
            if (combo.getEditor() != null) {
                combo.getEditor().clear();
                combo.getEditor().setPromptText(t("Example: Software and IT services"));
            }
        }
        return combo;
    }

    private String selectedIndustry(ComboBox<String> industry) {
        String editorText = industry.getEditor() == null ? "" : industry.getEditor().getText();
        String value = DashboardI18n.source(editorText == null || editorText.isBlank() ? industry.getValue() : editorText);
        if (CUSTOM_INDUSTRY.equals(value)) {
            return "";
        }
        return value == null ? "" : value.trim();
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

    private StackPane createAvatar(Image image) {
        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("avatar");
        avatar.getChildren().add(createAvatarImageView(image, avatar));
        return avatar;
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
            case USERS -> "M8 11C10.2 11 12 9.2 12 7C12 4.8 10.2 3 8 3C5.8 3 4 4.8 4 7C4 9.2 5.8 11 8 11 M16 11C18.2 11 20 9.2 20 7C20 4.8 18.2 3 16 3 M3 21C3 16.8 6.2 14 10 14C13.8 14 17 16.8 17 21 M14 15C17.8 15 21 17.4 21 21";
            case BRIEFCASE -> "M5 7H19V20H5Z M9 7V5H15V7 M5 12H19";
            case DOCUMENT -> "M6 3H15L20 8V21H6Z M15 3V8H20 M9 13H17 M9 17H15";
            case SPARK -> "M12 3L14.6 8.4L20 11L14.6 13.6L12 19L9.4 13.6L4 11L9.4 8.4Z";
            case USER -> "M12 11C14.2 11 16 9.2 16 7C16 4.8 14.2 3 12 3C9.8 3 8 4.8 8 7C8 9.2 9.8 11 12 11 M4 21C4 16.8 7.6 14 12 14C16.4 14 20 16.8 20 21";
            case SLIDERS -> "M4 7H10 M14 7H20 M12 5V9 M4 17H12 M16 17H20 M14 15V19";
            case LOGOUT -> "M10 5H5V19H10 M14 8L18 12L14 16 M8 12H18";
            case CHEVRON_DOWN -> "M7 10L12 15L17 10";
            case CHEVRON_LEFT -> "M15 6L9 12L15 18";
            case CHEVRON_RIGHT -> "M9 6L15 12L9 18";
            case SUN -> "M12 4V2 M12 22V20 M4.9 4.9L3.5 3.5 M20.5 20.5L19.1 19.1 M4 12H2 M22 12H20 M4.9 19.1L3.5 20.5 M20.5 3.5L19.1 4.9 M12 17C14.8 17 17 14.8 17 12C17 9.2 14.8 7 12 7C9.2 7 7 9.2 7 12C7 14.8 9.2 17 12 17";
            case MOON -> "M21 14.8C19.8 15.3 18.5 15.5 17.1 15.3C12.9 14.8 9.6 11.5 9.1 7.3C8.9 5.9 9.1 4.6 9.6 3.4C6.1 4.5 3.5 7.8 3.5 11.7C3.5 16.6 7.4 20.5 12.3 20.5C16.2 20.5 19.5 18 21 14.8";
            case CHECK -> "M5 13L9 17L19 7";
            case X -> "M6 6L18 18 M18 6L6 18";
        };
    }

    private enum Icon {
        DASHBOARD,
        INBOX,
        USERS,
        BRIEFCASE,
        DOCUMENT,
        SPARK,
        USER,
        SLIDERS,
        LOGOUT,
        CHEVRON_DOWN,
        CHEVRON_LEFT,
        CHEVRON_RIGHT,
        SUN,
        MOON,
        CHECK,
        X
    }

    private static final class NavButton extends HBox {
        private final String title;

        private NavButton(String title) {
            this.title = title;
        }
    }
}

