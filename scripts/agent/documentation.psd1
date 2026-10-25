@{
    GaussianMetadataViews = @(@{ Manifest = 'docs/audits/math/reference/gaussian-sources-metadata-v1/metadata-view-manifest.json'; Sha256 = 'B3D2266B99A3377A5C3D38A9D0E37C39F349CE81DA68E4739B29755399A92109' })
    WindRawDiffViews = @(@{ Manifest = 'docs/audits/math/reference/wind-raw-diff-archival-v1/raw-diff-manifest.json'; Sha256 = '8D6EF96689C7A9D01ED38759C4B9C70DBC80DF5E162C4FF3DA50ED15D6C2FD55' })
    DocumentSourceContexts = @(@{
        Manifest = 'docs/audits/math/reference/source-context-resolution-v1/source-context-manifest.json'
        Sha256 = '5123E8AC003809D67E02190C2400F5F2E8D5C15192B8D3E82C7581B90940F797'
    })
    FrozenDiscoveryIndexViews = @(@{
        Manifest = 'docs/audits/math/reference/target-stopped-index-resolution-v1/resolution-manifest.json'
        Sha256 = '9417C9FDBF90AD4287F3A6B170C07CA7B618690E233C87C09CE52BEFD73D4946'
        SourceManifest = 'docs/audits/math/reference/target-async-repair-v1/review-packet.json'
        SourceManifestSha256 = '1D0AAFD48328A527D38065BFCDB5E2FB0502F740FDDAADD6D1EC9830A8111109'
        SourceManifestBytes = 9493
        SourceSidecar = 'docs/audits/math/reference/target-async-repair-v1/packet-sha256.txt'
        SourceSidecarSha256 = '1553403DF87F9FBAD4F7BE930D93CE1EB9DF03EC56F77E26A72B64E58AAF6521'
        SourceSidecarBytes = 65
        SourceRoot = 'docs/audits/math/reference/target-async-repair-v1'
        SourceArtifactCount = 24
        RawSnapshotPath = 'docs/audits/math/reference/target-stopped-index-resolution-v1/index.original.snapshot'
        RawBytes = 154
        RawSha256 = '9FCCBE4A03C05A90C8F4B28A79106BFF43E936172181E99153A88EB19F50A891'
        LivePath = 'docs/audits/math/reference/target-async-repair-v1/index.md'
        LiveBytes = 236
        LiveSha256 = '10F6BA691B94E909C7C51AC9A4B57CE9F1848BF4B082CFE0A58D862494ABB8BE'
    },
    @{ Manifest = 'docs/audits/math/reference/timer-wait-aware-index-resolution-v1/resolution-manifest.json'; Sha256 = '8710E4CED3BD05B36E6AB38F6D5DEDA16AD9430639D1EB6ED01F04C0B9619281'; ViewID = 'v1-root'; LivePath = 'docs/audits/math/reference/timer-draft-wait-aware-reg-v1/index.md' },
    @{ Manifest = 'docs/audits/math/reference/timer-wait-aware-index-resolution-v1/resolution-manifest.json'; Sha256 = '8710E4CED3BD05B36E6AB38F6D5DEDA16AD9430639D1EB6ED01F04C0B9619281'; ViewID = 'v1-protocol'; LivePath = 'docs/audits/math/reference/timer-draft-wait-aware-reg-v1/frozen-protocol/index.md' },
    @{ Manifest = 'docs/audits/math/reference/timer-wait-aware-index-resolution-v1/resolution-manifest.json'; Sha256 = '8710E4CED3BD05B36E6AB38F6D5DEDA16AD9430639D1EB6ED01F04C0B9619281'; ViewID = 'v2-root'; LivePath = 'docs/audits/math/reference/timer-draft-wait-aware-reg-v2/index.md' }
    )
    H04MetadataViews = @(@{ Manifest = 'docs/audits/math/reference/h04-route-reentry-metadata-v1/metadata-view-manifest.json'; Sha256 = 'A0A03345FA96CD56CD8C567F859E4A9DAF67D8DE41AA3FA5FB4E696E91C3B9D5' })
    FavoritesMetadataViews = @(@{
        Manifest = 'docs/audits/math/reference/favorites-green-metadata-v1/metadata-view-manifest.json'
        Sha256 = 'FBA985DEF7753D15717BE29C71830E2A14764D367DE138099BABBF2918F0D435'
        SourceManifest = 'docs/audits/math/reference/favorites-math-repair-green-v1/green-review-packet.json'
        SourceManifestSha256 = '821854C7C796F7C76EAA4826A193AE89629F3F806C3209D156CC13EB93D46DF2'
        SourceRoot = 'docs/audits/math/reference/favorites-math-repair-green-v1'
        SourceArtifactCount = 95
        RawSnapshotPath = 'docs/audits/math/reference/favorites-green-metadata-v1/repair-report.original.snapshot'
        RawBytes = 3038
        RawSha256 = 'B15017E99F7679FBCFC5F97E0135C513AC7F35C476739EF32DE03555072AFA58'
        PrefixPath = 'docs/audits/math/reference/favorites-green-metadata-v1/metadata-prefix.txt'
        LivePath = 'docs/audits/math/reference/favorites-math-repair-green-v1/repair-report.md'
    })
    NativeMetadataViews = @(@{
        Manifest = 'docs/audits/math/reference/native-log-metadata-v1/metadata-view-manifest.json'
        Sha256 = '5EAF3ACDADBE782D66374D1F510A4099F159A1DE85C639ED2F94FD76FFC8379F'
        ParentManifest = 'docs/audits/math/reference/native-log-resolution-v1/resolution-manifest.json'
        ParentSha256 = '29BCFFE954F2A4A0D5334DFB14BE48112E5AD58C892905D4E84A6EFF18FEB5B8'
        ArchivePath = 'docs/audits/math/reference/native-log-resolution-v1/original-h01.zip'
        ArchiveSha256 = 'CC00DDB9877A7DE3D73A7666DBF64CA108AFFDAE43CA95E34664183035928122'
        SourceManifestSha256 = '58A75648F4D956EC17DCE85D04636A01169FD81AF3A26E1F9AC1FB4002A30E50'
        ArchiveEntry = 'execution-report.md'
        RawBytes = 3812
        RawSha256 = 'D099F482BDECAF7E659186B535DEC745CCAFE5B436A071EFFE6CBB660F36CFB5'
        PrefixPath = 'docs/audits/math/reference/native-log-metadata-v1/metadata-prefix.txt'
        LivePath = 'docs/audits/math/reference/hitfactor-share-long-v1/execution-report.md'
    })
    NativeLogResolutions = @(@{
        Manifest = 'docs/audits/math/reference/native-log-resolution-v1/resolution-manifest.json'
        Sha256 = '29BCFFE954F2A4A0D5334DFB14BE48112E5AD58C892905D4E84A6EFF18FEB5B8'
        SourceManifestSha256 = '58A75648F4D956EC17DCE85D04636A01169FD81AF3A26E1F9AC1FB4002A30E50'
        ArtifactCount = 31
        ViewCount = 7
    })
    Roots = @('docs', '.agents', '.github', '.codex', '.claude')
    OkfBundleRoot = 'docs'
    Extensions = @('.md', '.txt', '.rst', '.adoc')
    ExcludedDirectories = @('.git', 'build', '.gradle', '.venv', 'node_modules', 'tools', 'bmad-method-audit')
    Skills = @('ballistic-table', 'data-layer', 'design-system', 'favorites-profiles',
        'hit-factor', 'mvi-architecture', 'settings-prefs', 'shot-timer',
        'sniper-mode', 'target-analysis', 'ui-navigation')
    Roles = @('doc-maintainer', 'test-engineer', 'qa-inspector', 'ballistics-math-auditor',
        'localization-specialist', 'artemis-runner', 'android-ui-designer')
    Templates = @('.agents/skills/SKILL_TEMPLATE.md')
}
