package com.abm.pubserver.mock;

import com.abm.ssp.common.data.bigtable.BidMeta;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class SpannerRepositoryMock implements SpannerRepository {

    public final Map<String, BidMeta> bidMetaMap = new HashMap<>();
    public final Map<Long, String> abmFormatBidMap = new HashMap<>();


    @Override
    public CompletableFuture<Void> saveBidMetaList(List<BidMeta> bidMetaList) {
        bidMetaList.forEach(bidMeta -> bidMetaMap.put(bidMeta.getAuctionId() + "-" + bidMeta.getNetworkId(), bidMeta));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> saveBidMetaListWithIndex(List<BidMeta> bidMetaList) {
        bidMetaList.forEach(bidMeta -> bidMetaMap.put(bidMeta.getAuctionId() + "-" + bidMeta.getNetworkId() + "_" + bidMeta.getIndex(), bidMeta));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> saveBidMeta(BidMeta bidMeta) {
        bidMetaMap.put(bidMeta.getAuctionId() + "-" + bidMeta.getNetworkId(), bidMeta);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> saveBidMetaWithIndex(BidMeta bidMeta) {
        bidMetaMap.put(bidMeta.getAuctionId() + "-" + bidMeta.getNetworkId() + "_" + bidMeta.getIndex(), bidMeta);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<BidMeta> getBidMeta(long auctionId, int networkId) {
        return CompletableFuture.completedFuture(bidMetaMap.get(auctionId + "-" + networkId));
    }

    @Override
    public CompletableFuture<BidMeta> getBidMetaByIndex(long auctionId, int networkId, int index) {
        return CompletableFuture.completedFuture(bidMetaMap.get(auctionId + "-" + networkId + "_" + index));
    }

    @Override
    public CompletableFuture<BidMeta> getBidMetaByIndexWithRetry(long auctionId, int networkId, int index) {
        return CompletableFuture.completedFuture(bidMetaMap.get(auctionId + "_" + networkId + "_" + index));
    }

    @Override
    public CompletableFuture<BidMeta> getBidMetaWithRetry(long auctionId, int networkId) {
        return CompletableFuture.completedFuture(bidMetaMap.get(auctionId + "_" + networkId));
    }

    @Override
    public CompletableFuture<Void> saveAbmFormatAdm(long auctionId, String abmFormatBid) {
        abmFormatBidMap.put(auctionId, abmFormatBid);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<String> getAbmFormatAdm(long auctionId) {
        return CompletableFuture.completedFuture(abmFormatBidMap.get(auctionId));
    }



    @Override
    public CompletableFuture<ByteBuffer> getMedia(long auctionId, int networkId, int index) {
        return CompletableFuture.completedFuture(bidMetaMap.get(auctionId + "_" + networkId + "_" + index).getMedia());
    }

    @Override
    public CompletableFuture<Void> saveMedia(long auctionId, int networkId, int index, ByteBuffer media) {
        BidMeta bidMeta = new BidMeta();
        bidMeta.setMedia(media);
        bidMetaMap.put(bidMeta.getAuctionId() + "_" + bidMeta.getNetworkId() + "_" + bidMeta.getIndex(), bidMeta);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Long> evictExpiredBidMeta() {
        return CompletableFuture.completedFuture(1L);
    }
}
