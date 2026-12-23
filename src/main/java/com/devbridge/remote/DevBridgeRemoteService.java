package com.devbridge.remote;

import com.devbridge.remote.dto.OfferDto;
import com.devbridge.remote.dto.RecommendationDto;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface DevBridgeRemoteService extends Remote {
    String ping() throws RemoteException;

    List<OfferDto> listPublishedOffers(int limit) throws RemoteException;

    List<RecommendationDto> recommendOffersForDeveloper(long developerId, int limit) throws RemoteException;

    List<RecommendationDto> recommendDevelopersForCompany(long companyId, int limit) throws RemoteException;
}
