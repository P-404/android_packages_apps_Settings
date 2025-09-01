/*
 * Copyright (C) 2025 Project 404
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.os.Bundle;

import com.android.internal.logging.nano.MetricsProto;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.search.BaseSearchIndexProvider;

import com.android.settingslib.search.SearchIndexable;

@SearchIndexable
public class QSDataUsageSettings extends SettingsPreferenceFragment {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.qs_data_usage_settings);
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.P404;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.qs_data_usage_settings);
}
