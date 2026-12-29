package org.schabi.newpipe.info_list.holder;

import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.FragmentActivity;

import org.schabi.newpipe.R;
import org.schabi.newpipe.download.DownloadDialog;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.info_list.InfoItemBuilder;
import org.schabi.newpipe.local.history.HistoryRecordManager;
import org.schabi.newpipe.util.SparseItemUtil;

/**
 * Card layout for stream.
 */
public class StreamCardInfoItemHolder extends StreamInfoItemHolder {

    public StreamCardInfoItemHolder(final InfoItemBuilder infoItemBuilder, final ViewGroup parent) {
        super(infoItemBuilder, R.layout.list_stream_card_item, parent);
    }

    @Override
    public void updateFromItem(final InfoItem infoItem,
                               final HistoryRecordManager historyRecordManager) {
        super.updateFromItem(infoItem, historyRecordManager);
        final View button = itemView.findViewById(R.id.ssDownloadButton);
        if (button == null) {
            return;
        }
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(v -> {
            Context context = v.getContext();
            while (context instanceof ContextWrapper && !(context instanceof FragmentActivity)) {
                context = ((ContextWrapper) context).getBaseContext();
            }
            if (!(context instanceof FragmentActivity)) {
                return;
            }
            final FragmentActivity activity = (FragmentActivity) context;
            SparseItemUtil.fetchStreamInfoAndSaveToDatabase(activity, infoItem.getServiceId(),
                    infoItem.getUrl(), info -> {
                        if (!activity.getSupportFragmentManager().isStateSaved()) {
                            new DownloadDialog(activity, info)
                                    .show(activity.getSupportFragmentManager(), "downloadDialog");
                        }
                    });
        });
    }
}
