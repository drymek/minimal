const releaseLink = document.getElementById('release');

fetch('https://api.github.com/repos/drymek/minimal/releases/latest')
  .then(response => response.ok ? response.json() : null)
  .then(release => {
    if (release?.tag_name) releaseLink.append(' ' + release.tag_name);
  })
  .catch(() => {
    // The link still leads to the latest release when the API is unavailable.
  });
