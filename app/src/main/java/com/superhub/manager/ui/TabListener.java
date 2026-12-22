package com.superhub.manager.ui;

import com.google.android.material.tabs.TabLayout;

import java.util.function.IntConsumer;

final class TabListener implements TabLayout.OnTabSelectedListener {
    private final IntConsumer selected;

    TabListener(IntConsumer selected) {
        this.selected = selected;
    }

    @Override
    public void onTabSelected(TabLayout.Tab tab) {
        selected.accept(tab.getPosition());
    }

    @Override
    public void onTabUnselected(TabLayout.Tab tab) {
    }

    @Override
    public void onTabReselected(TabLayout.Tab tab) {
    }
}
