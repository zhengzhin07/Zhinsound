**Zhinsound iOS 1.0.1 (build 28) · Bundled providers**

With music caching enabled, the app may look up stream URLs for up to three visible tracks after scrolling settles. This can share the recording information and IP address with the selected bundled audio provider before a tap. The app does not request the audio body for these hints. The speculative results are held in memory, limited to twelve entries and used for at most one minute. Disabling music caching disables visible-track preparation.

During playback the app may send recording information (title, artist, identifier) to another provider if a lookup or playback fails. Each contacted provider can see the connecting IP address. SoundCloud, YouTube, Bilibili and JioSaavn may handle audio lookups. Spotify, YouTube Music, SoundCloud, JioSaavn, QQ Music Metadata and CN Metadata may be queried to match a recording. Up to two audio providers may be contacted concurrently per recording when the first is slow. Lyrics lookups may use Spicy Lyrics and LRCLIB. If neither supplies lyrics, Lyrics.ovh may receive the artist and track title for a plain-text lookup. Per-track lyric timing preferences stay on the device. Piped and Jellyfin are skipped on a fresh installation. The app does not configure public servers or automatically enable listening history submissions to ListenBrainz, LastFM or TwinScrobble.

The Home screen requests chart metadata independently from Apple Music Vietnam and the public Zing MP3 #zingchart page. Artwork can load from the respective image hosts. No search terms, playback history or account data are sent to Zing by this chart reader. A labeled fallback list ships with the app and contains chart metadata and image URLs only. Song selection uses the existing audio providers.

The iOS app no longer displays the plugin installer. Upgrades keep existing data. A previously selected custom audio provider takes precedence over automatic source rotation. See [NOTICE](iosApp/iosApp/NOTICE.txt) for the provider list, source and attribution.

**Privacy Policy**

Kingkor Roy Tirtho built the Spotube app as an Open Source app. This SERVICE is provided by Kingkor Roy Tirtho at no cost and is intended for use as is.

This page is used to inform visitors regarding my policies with the collection, use, and disclosure of Personal Information if anyone decided to use my Service.

If you choose to use my Service, then you agree to the collection and use of information in relation to this policy. The Personal Information that I collect is used for providing and improving the Service. I will not use or share your information with anyone except as described in this Privacy Policy.

The terms used in this Privacy Policy have the same meanings as in our Terms and Conditions, which are accessible at Spotube unless otherwise defined in this Privacy Policy.

**Information Collection and Use**

For a better experience, while using our Service, I may require you to provide us with certain personally identifiable information. The information that I request will be retained on your device and is not collected by me in any way.

The app does use third-party services that may collect information used to identify you.

Link to the privacy policy of third-party service providers used by the app

*   [Google Play Services](https://www.google.com/policies/privacy/)

**Log Data**

Log Data may include information such as your device Internet Protocol (“IP”) address, device name, operating system version, the configuration of the app when utilizing my Service, the time and date of your use of the Service, and other statistics. But none of this info leaves your device. It's stored in a log-file on your device only accessible to you.

**Cookies**

Cookies are files with a small amount of data that are commonly used as anonymous unique identifiers. These are sent to your browser from the websites that you visit and are stored on your device's internal memory.

This Service does not use these “cookies” explicitly. How ever the some services may use cookies for their cause (e.g. improvement) but you can deny them once asked

**Service Providers**

I may employ third-party companies and individuals due to the following reasons:

*   To facilitate our Service;
*   To provide the Service on our behalf;
*   To perform Service-related services; or
*   To assist us in analyzing how our Service is used.

I want to inform users of this Service that these third parties have access to their Personal Information. The reason is to perform the tasks assigned to them on our behalf. However, they are obligated not to disclose or use the information for any other purpose.

**Security**

I value your trust in providing us your Personal Information, thus we are striving to use commercially acceptable means of protecting it. But remember that no method of transmission over the internet, or method of electronic storage is 100% secure and reliable, and I cannot guarantee its absolute security.

**Links to Other Sites**

This Service may contain links to other sites. If you click on a third-party link, you will be directed to that site. Note that these external sites are not operated by me. Therefore, I strongly advise you to review the Privacy Policy of these websites. I have no control over and assume no responsibility for the content, privacy policies, or practices of any third-party sites or services.

**Children’s Privacy**

These Services do not address anyone under the age of 13. I do not knowingly collect personally identifiable information from children under 13 years of age. In the case I discover that a child under 13 has provided me with personal information, I immediately delete this from our servers. If you are a parent or guardian and you are aware that your child has provided us with personal information, please contact me so that I will be able to do the necessary actions.

**Changes to This Privacy Policy**

I may update our Privacy Policy from time to time. Thus, you are advised to review this page periodically for any changes. I will notify you of any changes by posting the new Privacy Policy on this page.

This policy is effective as of 2022-04-01

**Contact Us**

If you have any questions or suggestions about my Privacy Policy, do not hesitate to contact me at team.spotube@proton.me