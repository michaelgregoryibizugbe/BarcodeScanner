/*
 * Barcode Scanner
 * Copyright (C) 2021  Atharok
 *
 * This file is part of Barcode Scanner.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.atharok.barcodescanner.presentation.views.fragments.main

import android.animation.LayoutTransition
import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import com.atharok.barcodescanner.R
import com.atharok.barcodescanner.common.utils.BARCODE_TYPE_ENUM_KEY
import com.atharok.barcodescanner.databinding.FragmentMainBarcodeCreatorListBinding
import com.atharok.barcodescanner.databinding.TemplateItemBarcodeCreatorBinding
import com.atharok.barcodescanner.domain.entity.barcode.BarcodeFormatDetails
import com.atharok.barcodescanner.presentation.intent.createStartActivityIntent
import com.atharok.barcodescanner.presentation.views.activities.BarcodeFormCreatorActivity
import com.atharok.barcodescanner.presentation.views.activities.BaseActivity

/**
 * QR code creator list — 1D barcode generation removed for the QR-focused fork.
 */
class MainBarcodeCreatorListFragment : Fragment() {

    private var _binding: FragmentMainBarcodeCreatorListBinding? = null
    private val viewBinding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMainBarcodeCreatorListBinding.inflate(inflater, container, false)
        return viewBinding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewBinding.fragmentMainCreateBarcodeListOuterView.layoutTransition?.setAnimateParentHierarchy(false)
        viewBinding.fragmentMainCreateBarcodeListOuterView.layoutTransition?.enableTransitionType(LayoutTransition.CHANGING)

        configureQrItemListView()
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        val activity: Activity = requireActivity()
        if(activity is BaseActivity){
            activity.lockDeviceRotation(false)
        }
    }

    private fun configureQrItemListView(){
        val qrCodeFormatDetails: List<BarcodeFormatDetails> = listOf(
            BarcodeFormatDetails.QR_TEXT,
            BarcodeFormatDetails.QR_AGENDA,
            BarcodeFormatDetails.QR_APPLICATION,
            BarcodeFormatDetails.QR_CONTACT,
            BarcodeFormatDetails.QR_EPC,
            BarcodeFormatDetails.QR_LOCALISATION,
            BarcodeFormatDetails.QR_MAIL,
            BarcodeFormatDetails.QR_PHONE,
            BarcodeFormatDetails.QR_SMS,
            BarcodeFormatDetails.QR_URL,
            BarcodeFormatDetails.QR_WIFI
        )

        configureItemListView(viewBinding.fragmentMainCreateBarcodeListQrLinearLayout, qrCodeFormatDetails)
    }

    private fun configureItemListView(linearLayout: LinearLayout, barCodeTypeList: List<BarcodeFormatDetails>){

        val inflater = LayoutInflater.from(requireContext())

        barCodeTypeList.forEach {
            val itemViewBinding = TemplateItemBarcodeCreatorBinding.inflate(inflater, linearLayout, false)

            itemViewBinding.templateItemBarcodeCreatorTextView.text = getString(it.stringResource)
            itemViewBinding.templateItemBarcodeCreatorImageView.setImageResource(it.drawableResource)

            itemViewBinding.root.setOnClickListener { _ ->
                onClickItem(itemViewBinding.root, it)
            }
            itemViewBinding.root.contentDescription = getString(it.stringResource)

            linearLayout.addView(itemViewBinding.root)
        }
    }

    private fun onClickItem(itemView: View, barcodeFormatDetails: BarcodeFormatDetails) {
        val intent = createStartActivityIntent(requireContext(), BarcodeFormCreatorActivity::class).apply {
            putExtra(BARCODE_TYPE_ENUM_KEY, barcodeFormatDetails)
        }

        val options = ActivityOptions.makeSceneTransitionAnimation(
            requireActivity(), itemView, getString(R.string.animation_activity_transition))

        startActivity(intent, options.toBundle())
    }
}
