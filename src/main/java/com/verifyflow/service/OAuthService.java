package com.verifyflow.service;

import com.verifyflow.entity.User;
import com.verifyflow.util.oauth.GitHubProfile;

public interface OAuthService {

    User findOrCreateFromGitHub(GitHubProfile profile);
}
