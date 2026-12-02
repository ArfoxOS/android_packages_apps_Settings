/*
 * Copyright (C) 2018 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.accounts;

import android.accounts.Account;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.view.View;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;

import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleObserver;
import androidx.lifecycle.OnLifecycleEvent;

import com.android.settings.R;
import com.android.settings.activityembedding.ActivityEmbeddingRulesController;
import com.android.settings.homepage.SettingsHomepageActivity;
import com.android.settings.overlay.FeatureFactory;

import java.net.URISyntaxException;
import java.util.List;

/**
 * Avatar related work to the onStart method of registered observable classes
 * in {@link SettingsHomepageActivity}.
 */
public class AvatarViewMixin implements LifecycleObserver {
    private static final String TAG = "AvatarViewMixin";

    private static final String KEY_AVATAR_ICON = "avatar_icon";

    private final Context mContext;
    private final ImageView mAvatarView;

    /**
     * @return true if the avatar icon is supported.
     */
    public static boolean isAvatarSupported(Context context) {
        if (!context.getResources().getBoolean(R.bool.config_show_avatar_in_homepage)) {
            Log.d(TAG, "Feature disabled by config. Skipping");
            return false;
        }
        return true;
    }

    public AvatarViewMixin(SettingsHomepageActivity activity, ImageView avatarView) {
        mContext = activity.getApplicationContext();
        mAvatarView = avatarView;
        if (mAvatarView == null) {
            return;
        }
        if (!isPackageInstalled("com.google.android.gms")) {
            mAvatarView.setVisibility(View.GONE);
            return;
        }
        mAvatarView.setOnClickListener(v -> {
            Intent intent;
            try {
                final String uri = mContext.getResources().getString(R.string.config_account_intent_uri);
                intent = Intent.parseUri(uri, Intent.URI_INTENT_SCHEME);
            } catch (URISyntaxException e) {
                Log.w(TAG, "Error parsing avatar mixin intent, skipping", e);
                return;
            }

            final List<ResolveInfo> matchedIntents = mContext.getPackageManager().queryIntentActivities(intent,
                    PackageManager.MATCH_SYSTEM_ONLY);
            if (matchedIntents.isEmpty()) {
                Log.w(TAG, "Cannot find any matching action VIEW_ACCOUNT intent.");
                return;
            }

            // Set a component name since activity embedding requires a component name for
            // registering a rule.
            intent.setComponent(matchedIntents.get(0).getComponentInfo().getComponentName());
            ActivityEmbeddingRulesController.registerTwoPanePairRuleForSettingsHome(
                    mContext,
                    intent.getComponent(),
                    intent.getAction(),
                    false /* finishPrimaryWithSecondary */,
                    true /* finishSecondaryWithPrimary */,
                    false /* clearTop */);

            FeatureFactory.getFeatureFactory().getMetricsFeatureProvider()
                    .logSettingsTileClick(KEY_AVATAR_ICON, SettingsEnums.SETTINGS_HOMEPAGE);

            // Here may have two different UI while start the activity.
            // It will display adding account UI when device has no any account.
            // It will display account information page when intent added the specified
            // account.
            activity.startActivity(intent);
        });
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_START)
    public void onStart() {
        if (!isPackageInstalled("com.google.android.gms")) {
            mAvatarView.setVisibility(View.GONE);
            return;
        }
        loadAccount();
    }

    private boolean isPackageInstalled(String packageName) {
        try {
            mContext.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @VisibleForTesting
    boolean hasAccount() {
        final Account[] accounts = FeatureFactory.getFeatureFactory().getAccountFeatureProvider()
                .getAccounts(mContext);
        return (accounts != null) && (accounts.length > 0);
    }

    private void loadAccount() {
        // GMS provides the avatar through its own content provider.
        try {
            Uri uri = Uri.parse("content://com.google.android.gms.settings.persistent/getGoogleSettingsIcon");
            Bundle bundle = mContext.getContentResolver().call(uri, "getGoogleSettingsIcon", null, null);
            if (bundle != null) {
                android.graphics.drawable.Icon icon = bundle.getParcelable("com.android.settings.icon_raw");
                if (icon != null) {
                    mAvatarView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                    mAvatarView.setImageIcon(icon);
                    return;
                }
                String pkg = bundle.getString("com.android.settings.icon_package");
                int resId = bundle.getInt("com.android.settings.icon", 0);
                if (pkg != null && resId != 0) {
                    try {
                        Drawable d = mContext.getPackageManager()
                                .getResourcesForApplication(pkg).getDrawable(resId, null);
                        mAvatarView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                        mAvatarView.setImageDrawable(d);
                        return;
                    } catch (Exception e) {
                        Log.w(TAG, "Cannot load GMS avatar drawable", e);
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Cannot query GMS avatar provider", e);
        }

        mAvatarView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        mAvatarView.setImageResource(R.drawable.ic_account_circle_24dp);
    }
}
