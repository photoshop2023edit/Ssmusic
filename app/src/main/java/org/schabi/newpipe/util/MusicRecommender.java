package org.schabi.newpipe.util;

import android.content.Context;

import org.schabi.newpipe.NewPipeDatabase;
import org.schabi.newpipe.database.stream.StreamStatisticsEntry;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.local.history.HistoryRecordManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Builds the "For You" feed from on-device search and watch history. */
public final class MusicRecommender {
    private MusicRecommender() { }

    public static Single<List<StreamInfoItem>> load(final Context context) {
        final Single<List<String>> searches = NewPipeDatabase.getInstance(context)
                .searchHistoryDAO().getUniqueEntries(3).first(new ArrayList<>())
                .map(list -> new ArrayList<>(list));
        final Single<List<StreamStatisticsEntry>> history = new HistoryRecordManager(context)
                .getStreamStatistics().first(new ArrayList<>())
                .map(list -> new ArrayList<>(list));

        return Single.zip(searches, history, (terms, watched) -> {
            final Set<String> queries = new LinkedHashSet<>(terms);
            final List<StreamStatisticsEntry> sorted = new ArrayList<>(watched);
            Collections.sort(sorted, (a, b) ->
                    Long.compare(b.getWatchCount(), a.getWatchCount()));
            for (final StreamStatisticsEntry entry : sorted) {
                if (queries.size() >= 5) {
                    break;
                }
                final String artist = entry.getStreamEntity().getUploader();
                if (!artist.isEmpty()) {
                    queries.add(artist + " songs");
                }
            }
            return new ArrayList<>(queries);
        })
                .subscribeOn(Schedulers.io())
                .flatMap(queries -> Flowable.fromIterable(queries)
                        .concatMapSingle(MusicRecommender::search)
                        .toList())
                .map(MusicRecommender::mix)
                .onErrorReturnItem(new ArrayList<>());
    }

    private static Single<List<StreamInfoItem>> search(final String query) {
        return ExtractorHelper
                .searchFor(0, query, Collections.singletonList("music_songs"), "")
                .map(info -> {
                    final List<StreamInfoItem> songs = new ArrayList<>();
                    for (final InfoItem item : info.getRelatedItems()) {
                        if (item instanceof StreamInfoItem
                                && !((StreamInfoItem) item).getStreamType().name()
                                .endsWith("LIVE_STREAM")) {
                            songs.add((StreamInfoItem) item);
                        }
                    }
                    return songs;
                })
                .onErrorReturnItem(new ArrayList<>());
    }

    /** Takes one song from each query in turn and drops duplicates. */
    private static List<StreamInfoItem> mix(final List<List<StreamInfoItem>> results) {
        final Map<String, StreamInfoItem> unique = new LinkedHashMap<>();
        for (int i = 0; i < 15; i++) {
            for (final List<StreamInfoItem> songs : results) {
                if (i < songs.size()) {
                    unique.put(songs.get(i).getUrl(), songs.get(i));
                }
            }
        }
        return new ArrayList<>(unique.values());
    }
}
