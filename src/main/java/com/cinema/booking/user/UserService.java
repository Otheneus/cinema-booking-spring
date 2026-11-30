package com.cinema.booking.user;

import com.cinema.booking.common.ApiException;
import com.cinema.booking.user.UserDtos.UpdateProfileRequest;
import com.cinema.booking.user.UserDtos.UserDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserDto get(long id) {
        return UserDto.of(load(id));
    }

    @Transactional
    public UserDto update(long id, UpdateProfileRequest req) {
        AppUser u = load(id);
        checkVersion(u, req.version());
        u.setFullName(req.fullName());
        u.setPhone(req.phone());
        users.saveAndFlush(u); // @Version guards the read -> write window
        return UserDto.of(u);
    }

    @Transactional
    public void delete(long id, long version) {
        AppUser u = load(id);
        checkVersion(u, version);
        users.delete(u);
        users.flush();
    }

    private AppUser load(long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
    }

    private static void checkVersion(AppUser u, long clientVersion) {
        if (u.getVersion() != clientVersion) {
            throw new ApiException(HttpStatus.CONFLICT, "VERSION_CONFLICT",
                    "Profile was changed elsewhere. Reload and try again.");
        }
    }
}
