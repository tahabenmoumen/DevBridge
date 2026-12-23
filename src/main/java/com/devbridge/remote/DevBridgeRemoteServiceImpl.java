package com.devbridge.remote;

import com.devbridge.metier.services.OfferService;
import com.devbridge.metier.services.RecommendationService;
import com.devbridge.remote.dto.OfferDto;
import com.devbridge.remote.dto.RecommendationDto;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

public class DevBridgeRemoteServiceImpl extends UnicastRemoteObject implements DevBridgeRemoteService {

    private final OfferService offerService = new OfferService();
    private final RecommendationService recommendationService = new RecommendationService();

    public DevBridgeRemoteServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public String ping() {
        return "DevBridge RMI backend is running";
    }

    @Override
    public List<OfferDto> listPublishedOffers(int limit) {
        return offerService.listPublishedOffers(limit).stream()
                .map(OfferDto::from)
                .toList();
    }

    @Override
    public List<RecommendationDto> recommendOffersForDeveloper(long developerId, int limit) {
        return recommendationService.recommendOffersForDeveloper(developerId, limit).stream()
                .map(recommendation -> new RecommendationDto(
                        recommendation.offer().getId() == null ? 0 : recommendation.offer().getId(),
                        recommendation.offer().getTitle(),
                        recommendation.offer().getCompany().getDisplayName(),
                        recommendation.displayScore(),
                        recommendation.reason()
                ))
                .toList();
    }

    @Override
    public List<RecommendationDto> recommendDevelopersForCompany(long companyId, int limit) {
        return recommendationService.recommendDevelopersForCompany(companyId, limit).stream()
                .map(recommendation -> new RecommendationDto(
                        recommendation.developer().id(),
                        recommendation.developer().displayName(),
                        recommendation.developer().skills(),
                        recommendation.displayScore(),
                        recommendation.reason()
                ))
                .toList();
    }
}
