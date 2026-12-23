package com.devbridge.ui.controllers;

import com.devbridge.ui.UserSession;
import com.devbridge.presentation.companydash.CompanyDashboardView;
import com.devbridge.presentation.devdash.DevDashboardView;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;

public class DashboardController {

    @FXML private StackPane dashboardHost;

    @FXML
    public void initialize() {
        String role = UserSession.getUserRole();
        boolean openProfile = UserSession.consumeProfileCompletionRequest() || UserSession.isProfileIncomplete();
        Node dashboard = "company".equals(role)
                ? new CompanyDashboardView(openProfile)
                : new DevDashboardView(openProfile);
        dashboardHost.getChildren().setAll(dashboard);
    }
}
