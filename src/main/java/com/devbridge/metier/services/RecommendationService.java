package com.devbridge.metier.services;

import com.devbridge.dao.ApplicationDao;
import com.devbridge.dao.OfferDao;
import com.devbridge.dao.UserDao;
import com.devbridge.metier.entities.OfferApplication;
import com.devbridge.metier.entities.OpportunityOffer;
import com.devbridge.metier.entities.UserAccount;
import jakarta.persistence.PersistenceException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class RecommendationService {

    private static final int DEFAULT_LIMIT = 9;
    private static final Set<String> STOP_WORDS = Set.of(
            "and", "the", "for", "with", "your", "you", "are", "this", "that",
            "scope", "deliverables", "mentorship", "timeline", "expected", "outcomes",
            "les", "des", "pour", "avec", "dans", "une", "aux", "vos", "sur", "stage"
    );
    private static final Map<String, List<String>> ALIASES = Map.ofEntries(
            Map.entry("analytics", List.of("data", "bi", "dashboard", "reporting")),
            Map.entry("analyse", List.of("data", "analytics", "bi")),
            Map.entry("dashboard", List.of("data", "analytics", "bi", "reporting")),
            Map.entry("power", List.of("powerbi", "bi", "dashboard", "reporting")),
            Map.entry("bi", List.of("powerbi", "analytics", "dashboard", "data")),
            Map.entry("machine", List.of("ml", "ai", "data", "modeling")),
            Map.entry("learning", List.of("ml", "ai", "modeling")),
            Map.entry("science", List.of("data", "analytics", "ml")),
            Map.entry("javafx", List.of("java", "desktop", "ui")),
            Map.entry("spring", List.of("java", "backend", "api")),
            Map.entry("postgresql", List.of("sql", "database", "data")),
            Map.entry("sql", List.of("database", "data", "postgresql")),
            Map.entry("frontend", List.of("ui", "web")),
            Map.entry("backend", List.of("api", "server")),
            Map.entry("full", List.of("frontend", "backend", "api", "web")),
            Map.entry("mobile", List.of("app", "android", "ios", "ui")),
            Map.entry("cloud", List.of("devops", "deployment", "server")),
            Map.entry("devops", List.of("cloud", "deployment", "server")),
            Map.entry("cybersecurity", List.of("security", "audit", "risk")),
            Map.entry("security", List.of("cybersecurity", "audit", "risk")),
            Map.entry("ux", List.of("ui", "design", "product")),
            Map.entry("design", List.of("ui", "ux", "product")),
            Map.entry("marketing", List.of("digital", "content", "analytics"))
    );

    private final OfferDao offerDao;
    private final UserDao userDao;
    private final ApplicationDao applicationDao;

    public RecommendationService() {
        this(new OfferDao(), new UserDao(), new ApplicationDao());
    }

    RecommendationService(OfferDao offerDao, UserDao userDao, ApplicationDao applicationDao) {
        this.offerDao = offerDao;
        this.userDao = userDao;
        this.applicationDao = applicationDao;
    }

    public List<RecommendedOffer> recommendOffersForDeveloper(long developerId, int limit) {
        try {
            UserAccount developer = userDao.findById(developerId)
                    .orElseThrow(() -> new OfferServiceException("Developer profile not found."));
            List<OpportunityOffer> offers = offerDao.findPublished(100);
            Map<String, Integer> developerTokens = developerTokenWeights(developer);
            List<Map<String, Integer>> corpus = new ArrayList<>();
            corpus.add(developerTokens);
            for (OpportunityOffer offer : offers) {
                corpus.add(singleOfferTokenWeights(offer));
            }

            return offers.stream()
                    .map(offer -> {
                        CompatibilityScore compatibility = calculateCompatibility(developer, offer, corpus);
                        return new RecommendedOffer(offer, compatibility.score(), compatibility.reason());
                    })
                    .sorted(Comparator.comparingInt(RecommendedOffer::score).reversed())
                    .limit(normalizeLimit(limit))
                    .toList();
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public List<RecommendedDeveloper> recommendDevelopersForCompany(long companyId, int limit) {
        try {
            List<OpportunityOffer> offers = offerDao.findByCompany(companyId).stream()
                    .filter(OpportunityOffer::isPublished)
                    .toList();
            Map<String, Integer> companyNeedTokens = offerTokenWeights(offers);
            List<UserAccount> developers = userDao.findDevelopers(100);
            List<Map<String, Integer>> corpus = new ArrayList<>();
            corpus.add(companyNeedTokens);
            for (UserAccount developer : developers) {
                corpus.add(developerTokenWeights(developer));
            }

            return developers.stream()
                    .map(developer -> scoreDeveloper(developer, companyNeedTokens, corpus))
                    .sorted(Comparator.comparingInt(RecommendedDeveloper::score).reversed())
                    .limit(normalizeLimit(limit))
                    .toList();
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private RecommendedOffer scoreOffer(OpportunityOffer offer, Map<String, Integer> profileTokens) {
        Map<String, Integer> offerTokens = singleOfferTokenWeights(offer);
        TrainedMatch trainedMatch = trainedMatch(null, offer, profileTokens, offerTokens, List.of(profileTokens, offerTokens));
        Match match = trainedMatch.match();
        int score = trainedMatch.score();
        return new RecommendedOffer(offer, score, reason(match, offer.getCategory()));
    }

    private RecommendedDeveloper scoreDeveloper(UserAccount developer, Map<String, Integer> companyNeedTokens,
                                                List<Map<String, Integer>> corpus) {
        Map<String, Integer> developerTokens = developerTokenWeights(developer);
        TrainedMatch trainedMatch = trainedMatch(developer, null, developerTokens, companyNeedTokens, corpus);
        Match match = trainedMatch.match();
        int score = trainedMatch.score();
        return new RecommendedDeveloper(developer, score, reason(match, developer.profileTitle()));
    }

    public CompatibilityScore calculateCompatibility(UserAccount developer, OpportunityOffer offer) {
        if (developer == null || offer == null) {
            return new CompatibilityScore(0, "Missing developer or offer details.");
        }
        return calculateCompatibility(developer, offer, List.of(developerTokenWeights(developer), singleOfferTokenWeights(offer)));
    }

    private CompatibilityScore calculateCompatibility(UserAccount developer, OpportunityOffer offer,
                                                      List<Map<String, Integer>> corpus) {
        Map<String, Integer> developerTokens = developerTokenWeights(developer);
        Map<String, Integer> offerTokens = singleOfferTokenWeights(offer);

        TrainedMatch trainedMatch = trainedMatch(developer, offer, developerTokens, offerTokens, corpus);
        Match match = trainedMatch.match();
        int score = trainedMatch.score();
        return new CompatibilityScore(score, reason(match, offer.getTitle()));
    }

    private Map<String, Integer> developerTokenWeights(UserAccount developer) {
        Map<String, Integer> tokens = new HashMap<>();
        addWeightedTokens(tokens, developer.profileTitle(), 7);
        addWeightedTokens(tokens, developer.skills(), 8);
        addWeightedTokens(tokens, developer.getExpertiseLevel(), 4);
        addWeightedTokens(tokens, developer.about(), 2);
        addWeightedTokens(tokens, developer.displayName(), 1);
        return tokens;
    }

    private Map<String, Integer> offerTokenWeights(List<OpportunityOffer> offers) {
        Map<String, Integer> tokens = new HashMap<>();
        for (OpportunityOffer offer : offers) {
            addWeightedTokens(tokens, offer.getTitle(), 6);
            addWeightedTokens(tokens, offer.getCategory(), 5);
            addWeightedTokens(tokens, offer.getDescription(), 2);
        }
        return tokens;
    }

    private Map<String, Integer> singleOfferTokenWeights(OpportunityOffer offer) {
        Map<String, Integer> tokens = new HashMap<>();
        addWeightedTokens(tokens, offer.getDescription(), 8);
        addWeightedTokens(tokens, offer.getTitle(), 4);
        addWeightedTokens(tokens, offer.getCategory(), 5);
        addWeightedTokens(tokens, offer.getWorkMode(), 1);
        return tokens;
    }

    private void addWeightedTokens(Map<String, Integer> target, String value, int weight) {
        for (String token : tokenize(value)) {
            target.merge(token, weight, Integer::sum);
            for (String alias : ALIASES.getOrDefault(token, List.of())) {
                target.merge(alias, Math.max(1, weight - 2), Integer::sum);
            }
        }
    }

    private List<String> tokenize(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        Set<String> tokens = new LinkedHashSet<>();
        for (String token : value.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+")) {
            if (token.length() >= 2 && !STOP_WORDS.contains(token)) {
                tokens.add(token);
            }
        }
        return List.copyOf(tokens);
    }

    private Match match(Map<String, Integer> left, Map<String, Integer> right) {
        if (left.isEmpty() || right.isEmpty()) {
            List<String> missingTokens = right.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .map(Map.Entry::getKey)
                    .limit(4)
                    .toList();
            return new Match(0, List.of(), missingTokens, "Weighted token baseline");
        }
        int score = 0;
        List<String> matchedTokens = new ArrayList<>();
        for (Map.Entry<String, Integer> token : left.entrySet()) {
            Integer rightWeight = right.get(token.getKey());
            if (rightWeight != null) {
                score += Math.min(token.getValue(), rightWeight);
                matchedTokens.add(token.getKey());
            }
        }
        matchedTokens.sort(Comparator.naturalOrder());
        List<String> missingTokens = right.entrySet().stream()
                .filter(entry -> !left.containsKey(entry.getKey()))
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(4)
                .toList();
        return new Match(score, matchedTokens, missingTokens, "Weighted token baseline");
    }

    private Match mlMatch(Map<String, Integer> profileTokens, Map<String, Integer> offerTokens,
                          List<Map<String, Integer>> corpus) {
        if (profileTokens.isEmpty() || offerTokens.isEmpty()) {
            return new Match(0, List.of(), topMissingTokens(profileTokens, offerTokens), "TF-IDF cosine similarity fallback");
        }

        Map<String, Double> idf = inverseDocumentFrequency(corpus);
        Map<String, Double> profileVector = tfIdfVector(profileTokens, idf);
        Map<String, Double> offerVector = tfIdfVector(offerTokens, idf);
        double similarity = cosineSimilarity(profileVector, offerVector);

        List<String> matchedTokens = offerVector.keySet().stream()
                .filter(profileVector::containsKey)
                .sorted(Comparator
                        .comparingDouble((String token) -> offerVector.get(token) + profileVector.get(token))
                        .reversed())
                .limit(6)
                .toList();
        List<String> missingTokens = topMissingTokens(profileTokens, offerTokens);
        return new Match((int) Math.round(similarity * 100), matchedTokens, missingTokens, "TF-IDF cosine similarity fallback");
    }

    private TrainedMatch trainedMatch(UserAccount developer, OpportunityOffer offer,
                                      Map<String, Integer> profileTokens,
                                      Map<String, Integer> offerTokens,
                                      List<Map<String, Integer>> corpus) {
        Match tfIdfMatch = mlMatch(profileTokens, offerTokens, corpus);
        LogisticModel model = trainLogisticModel(corpus);
        if (!model.trained()) {
            return new TrainedMatch(tfIdfMatch, mlScore(tfIdfMatch, developer == null ? 0 : profileCompletenessBonus(developer)));
        }

        double[] features = features(developer, offer, profileTokens, offerTokens, corpus);
        int score = clamp((int) Math.round(model.predict(features) * 100), 20, 98);
        Match trained = new Match(tfIdfMatch.score(), tfIdfMatch.tokens(), tfIdfMatch.missingTokens(),
                "Trained logistic regression model");
        return new TrainedMatch(trained, score);
    }

    private LogisticModel trainLogisticModel(List<Map<String, Integer>> baseCorpus) {
        List<OfferApplication> trainingRows;
        try {
            trainingRows = applicationDao.findTrainingApplications();
        } catch (RuntimeException e) {
            return LogisticModel.untrained();
        }

        long positives = trainingRows.stream()
                .filter(row -> OfferApplication.STATUS_ACCEPTED.equals(row.getStatus()))
                .count();
        long negatives = trainingRows.stream()
                .filter(row -> OfferApplication.STATUS_REJECTED.equals(row.getStatus()))
                .count();
        if (positives == 0 || negatives == 0 || trainingRows.size() < 4) {
            return LogisticModel.untrained();
        }

        List<Map<String, Integer>> corpus = new ArrayList<>(baseCorpus);
        for (OfferApplication row : trainingRows) {
            corpus.add(developerTokenWeights(row.getDeveloper()));
            corpus.add(singleOfferTokenWeights(row.getOffer()));
        }

        List<TrainingExample> examples = new ArrayList<>();
        for (OfferApplication row : trainingRows) {
            int label = OfferApplication.STATUS_ACCEPTED.equals(row.getStatus()) ? 1 : 0;
            Map<String, Integer> developerTokens = developerTokenWeights(row.getDeveloper());
            Map<String, Integer> offerTokens = singleOfferTokenWeights(row.getOffer());
            examples.add(new TrainingExample(features(row.getDeveloper(), row.getOffer(), developerTokens, offerTokens, corpus), label));
        }
        return LogisticModel.train(examples);
    }

    private double[] features(UserAccount developer, OpportunityOffer offer,
                              Map<String, Integer> profileTokens,
                              Map<String, Integer> offerTokens,
                              List<Map<String, Integer>> corpus) {
        Match tfIdf = mlMatch(profileTokens, offerTokens, corpus);
        double tfIdfSimilarity = tfIdf.score() / 100.0;
        double overlap = weightedOverlap(profileTokens, offerTokens);
        double completeness = developer == null ? 0 : profileCompletenessBonus(developer) / 13.0;
        double titleMatch = developer == null || offer == null ? 0
                : tokenOverlap(tokenize(developer.profileTitle()), tokenize(offer.getTitle()));
        double categoryMatch = developer == null || offer == null ? 0
                : tokenOverlap(tokenize(developer.skills() + " " + developer.profileTitle()), tokenize(offer.getCategory()));
        double modeMatch = developer == null || offer == null ? 0
                : tokenOverlap(tokenize(developer.about() + " " + developer.skills()), tokenize(offer.getWorkMode()));
        return new double[]{tfIdfSimilarity, overlap, completeness, titleMatch, categoryMatch, modeMatch};
    }

    private double weightedOverlap(Map<String, Integer> left, Map<String, Integer> right) {
        if (left.isEmpty() || right.isEmpty()) {
            return 0;
        }
        double shared = 0;
        double total = 0;
        for (Map.Entry<String, Integer> entry : right.entrySet()) {
            total += entry.getValue();
            if (left.containsKey(entry.getKey())) {
                shared += Math.min(left.get(entry.getKey()), entry.getValue());
            }
        }
        return total == 0 ? 0 : shared / total;
    }

    private double tokenOverlap(List<String> left, List<String> right) {
        if (left.isEmpty() || right.isEmpty()) {
            return 0;
        }
        Set<String> leftSet = new LinkedHashSet<>(left);
        long shared = right.stream().filter(leftSet::contains).count();
        return shared / (double) right.size();
    }

    private Map<String, Double> inverseDocumentFrequency(List<Map<String, Integer>> corpus) {
        Map<String, Integer> documentFrequency = new HashMap<>();
        for (Map<String, Integer> document : corpus) {
            for (String token : document.keySet()) {
                documentFrequency.merge(token, 1, Integer::sum);
            }
        }

        int documentCount = Math.max(1, corpus.size());
        Map<String, Double> idf = new HashMap<>();
        for (Map.Entry<String, Integer> entry : documentFrequency.entrySet()) {
            idf.put(entry.getKey(), Math.log((documentCount + 1.0) / (entry.getValue() + 1.0)) + 1.0);
        }
        return idf;
    }

    private Map<String, Double> tfIdfVector(Map<String, Integer> tokens, Map<String, Double> idf) {
        Map<String, Double> vector = new HashMap<>();
        int total = tokens.values().stream().mapToInt(Integer::intValue).sum();
        if (total <= 0) {
            return vector;
        }
        for (Map.Entry<String, Integer> entry : tokens.entrySet()) {
            double tf = entry.getValue() / (double) total;
            vector.put(entry.getKey(), tf * idf.getOrDefault(entry.getKey(), 1.0));
        }
        return vector;
    }

    private double cosineSimilarity(Map<String, Double> left, Map<String, Double> right) {
        double dot = 0;
        double leftNorm = 0;
        double rightNorm = 0;
        for (double value : left.values()) {
            leftNorm += value * value;
        }
        for (double value : right.values()) {
            rightNorm += value * value;
        }
        for (Map.Entry<String, Double> entry : left.entrySet()) {
            dot += entry.getValue() * right.getOrDefault(entry.getKey(), 0.0);
        }
        if (leftNorm == 0 || rightNorm == 0) {
            return 0;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private List<String> topMissingTokens(Map<String, Integer> profileTokens, Map<String, Integer> offerTokens) {
        return offerTokens.entrySet().stream()
                .filter(entry -> !profileTokens.containsKey(entry.getKey()))
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(4)
                .toList();
    }

    private int mlScore(Match match, int completenessBonus) {
        return clamp((int) Math.round(20 + match.score() * 0.72 + completenessBonus * 0.45), 20, 98);
    }

    private int profileCompletenessBonus(UserAccount developer) {
        int bonus = 0;
        if (hasText(developer.skills())) {
            bonus += 5;
        }
        if (hasText(developer.portfolio())) {
            bonus += 4;
        }
        if (hasText(developer.about())) {
            bonus += 4;
        }
        return bonus;
    }

    private String reason(Match match, String context) {
        String target = hasText(context) ? context : "this offer";
        if (match.score() <= 0) {
            return match.modelName() + ". No strong overlap with " + target + ". Weak points: "
                    + missingWorkPoints(match.previewMissingTokens()) + ".";
        }
        if (match.missingTokens().isEmpty()) {
            return match.modelName() + ". Strong overlap with " + target + ". Strengths: "
                    + workPoints(match.previewTokens()) + ".";
        }
        return match.modelName() + ". Strengths: " + workPoints(match.previewTokens())
                + ". Weak points: " + missingWorkPoints(match.previewMissingTokens()) + ".";
    }

    private String workPoints(List<String> tokens) {
        List<String> points = new ArrayList<>();
        for (String token : tokens) {
            points.add(workPoint(token, false));
        }
        return joinUnique(points, "profile details aligned with the offer");
    }

    private String missingWorkPoints(List<String> tokens) {
        List<String> points = new ArrayList<>();
        for (String token : tokens) {
            points.add(workPoint(token, true));
        }
        return joinUnique(points, "key project requirements are not visible in the profile");
    }

    private String workPoint(String token, boolean missing) {
        String prefix = missing ? "missing " : "";
        return switch (token) {
            case "data", "analytics", "analyse" -> prefix + "data analysis experience for business decisions";
            case "dashboard", "reporting" -> prefix + "dashboard/reporting delivery experience";
            case "bi", "powerbi" -> prefix + "Power BI or BI reporting skills";
            case "machine", "learning", "ml", "ai", "modeling" -> prefix + "machine learning/modeling experience";
            case "sql", "database", "postgresql" -> prefix + "SQL/database practice";
            case "java", "javafx" -> prefix + "Java/JavaFX application development";
            case "spring", "backend", "api", "server" -> prefix + "backend API development";
            case "ui", "frontend", "web" -> prefix + "user interface/frontend implementation";
            case "mobile", "android", "ios" -> prefix + "mobile application delivery";
            case "cloud", "devops", "deployment" -> prefix + "cloud deployment or DevOps practice";
            case "cybersecurity", "security", "audit", "risk" -> prefix + "security and risk awareness";
            case "ux", "design", "product" -> prefix + "UX/product design understanding";
            case "marketing", "digital", "content" -> prefix + "digital marketing or content delivery";
            case "remote", "hybrid", "site" -> prefix + "availability for the requested work mode";
            default -> prefix + token + " experience";
        };
    }

    private String joinUnique(List<String> values, String fallback) {
        List<String> unique = values.stream()
                .filter(this::hasText)
                .distinct()
                .limit(3)
                .toList();
        return unique.isEmpty() ? fallback : String.join("; ", unique);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private int normalizeLimit(int limit) {
        return limit <= 0 ? DEFAULT_LIMIT : limit;
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private OfferServiceException databaseException(PersistenceException e) {
        return new OfferServiceException(
                "Database connection failed. Check PostgreSQL is running and the DevBridge database exists.",
                e
        );
    }

    private record Match(int score, List<String> tokens, List<String> missingTokens, String modelName) {
        private List<String> previewTokens() {
            return tokens.stream().limit(4).toList();
        }

        private List<String> previewMissingTokens() {
            return missingTokens.stream().limit(4).toList();
        }
    }

    private record TrainedMatch(Match match, int score) {
    }

    private record TrainingExample(double[] features, int label) {
    }

    private record LogisticModel(double[] weights, boolean trained) {
        private static LogisticModel untrained() {
            return new LogisticModel(new double[0], false);
        }

        private static LogisticModel train(List<TrainingExample> examples) {
            int featureCount = examples.getFirst().features().length;
            double[] weights = new double[featureCount + 1];
            double learningRate = 0.18;
            double regularization = 0.002;

            for (int epoch = 0; epoch < 650; epoch++) {
                for (TrainingExample example : examples) {
                    double prediction = sigmoid(linear(weights, example.features()));
                    double error = prediction - example.label();
                    weights[0] -= learningRate * error;
                    for (int i = 0; i < featureCount; i++) {
                        double gradient = error * example.features()[i] + regularization * weights[i + 1];
                        weights[i + 1] -= learningRate * gradient;
                    }
                }
            }
            return new LogisticModel(weights, true);
        }

        private double predict(double[] features) {
            if (!trained) {
                return 0;
            }
            return sigmoid(linear(weights, features));
        }

        private static double linear(double[] weights, double[] features) {
            double value = weights[0];
            for (int i = 0; i < features.length; i++) {
                value += weights[i + 1] * features[i];
            }
            return value;
        }

        private static double sigmoid(double value) {
            if (value < -35) {
                return 0;
            }
            if (value > 35) {
                return 1;
            }
            return 1.0 / (1.0 + Math.exp(-value));
        }
    }
}
