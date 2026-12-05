package com.talent.animescrap.ui.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.navArgs
import androidx.preference.PreferenceManager
import coil.load
import com.google.android.material.button.MaterialButton
import com.talent.animescrap.R
import com.talent.animescrap.databinding.FragmentAnimeBinding
import com.talent.animescrap.ui.viewmodels.AnimeDetailsViewModel
import com.talent.animescrap_common.model.AnimeDetails
import com.talent.animescrap_common.model.WatchLink
import com.talent.animescrapsources.SourceSelector
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AnimeFragment : Fragment() {

    private var _binding: FragmentAnimeBinding? = null
    private val binding get() = _binding!!
    private val args: AnimeFragmentArgs by navArgs()
    private val animeDetailsViewModel: AnimeDetailsViewModel by viewModels()
    private var animeDetails: AnimeDetails? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnimeBinding.inflate(inflater, container, false)
        val animeLink = args.animeLink.orEmpty()
        val selectedSource = PreferenceManager.getDefaultSharedPreferences(requireContext())
            .getString(SourceSelector.SOURCE_KEY, SourceSelector.ANILIST) ?: SourceSelector.ANILIST

        animeDetailsViewModel.checkFavorite(animeLink, selectedSource)
        animeDetailsViewModel.isAnimeFav.observe(viewLifecycleOwner) { isFav ->
            binding.buttonFavorite.setImageResource(
                if (isFav) R.drawable.ic_heart_minus else R.drawable.ic_heart_plus
            )
            binding.favCard.setOnClickListener {
                val details = animeDetails ?: return@setOnClickListener
                if (isFav) animeDetailsViewModel.removeFav(animeLink, selectedSource)
                else animeDetailsViewModel.addToFav(
                    animeLink, details.animeName, details.animeCover, selectedSource
                )
            }
        }

        binding.pageLayout.visibility = View.GONE
        binding.progressbarInPage.visibility = View.VISIBLE

        animeDetailsViewModel.animeDetails.observe(viewLifecycleOwner) { details: AnimeDetails? ->
            binding.progressbarInPage.visibility = View.GONE
            if (details == null) {
                binding.errorCard.visibility = View.VISIBLE
            } else {
                showDetails(details)
            }
        }
        animeDetailsViewModel.getAnimeDetails(animeLink)

        return binding.root
    }

    private fun showDetails(details: AnimeDetails) {
        animeDetails = details
        binding.animeNameTxt.text = details.animeName
        binding.animeInfoTxt.text = details.animeInfo
        binding.animeDetailsTxt.text = details.animeDesc
        listOf(binding.backgroundImage, binding.coverAnime).forEach {
            it.load(details.animeCover) {
                crossfade(true)
                error(R.drawable.ic_broken_image)
            }
        }

        binding.watchLinks.removeAllViews()
        if (details.watchLinks.isEmpty()) {
            binding.watchLinks.addView(
                TextView(requireContext()).apply { setText(R.string.no_watch_links) }
            )
        }
        (details.watchLinks + details.pageLink).forEach { addLinkButton(it) }

        binding.errorCard.visibility = View.GONE
        binding.pageLayout.visibility = View.VISIBLE
    }

    private fun addLinkButton(link: WatchLink) {
        val button = MaterialButton(requireContext()).apply {
            text = link.label
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { open(link.url) }
        }
        binding.watchLinks.addView(button)
    }

    private fun open(url: String) {
        val uri = Uri.parse(url)
        if (uri.scheme != "https" && uri.scheme != "http") return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.no_app_for_link, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
