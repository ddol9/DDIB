import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import { Edit2, Check } from 'lucide-react';
import { buildApiUrl } from '@/shared/api/httpClient';
import { paths } from '@/app/router/paths';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { clearAuth, getAccessToken, getUserId } from '@/shared/storage/authStorage';

export function ProfileManager() {
    const navigate = useNavigate();
    const [isEditing, setIsEditing] = useState(false);
    const [profileName, setProfileName] = useState('');
    const [phoneNumber, setPhoneNumber] = useState('');
    const [userId, setUserId] = useState('');
    const [createdAt, setCreatedAt] = useState('');
    const [role, setRole] = useState('');

    const handleUnauthorized = () => {
        clearAuth();
        navigate(paths.login, { replace: true });
    };

    const getAuthHeaders = () => {
        const userId = getUserId();
        if (!userId) {
            return null;
        }
        const headers = { 'X-User-Id': userId };
        const accessToken = getAccessToken();
        if (accessToken) {
            headers.Authorization = `Bearer ${accessToken}`;
        }
        return headers;
    };

    useEffect(() => {
        const fetchProfile = async () => {
            try {
                const headers = getAuthHeaders();
                if (!headers) {
                    handleUnauthorized();
                    return;
                }
                const response = await fetch(buildApiUrl('/users/me'), {
                    headers,
                });

                if (response.status === 401) {
                    handleUnauthorized();
                    return;
                }

                if (!response.ok) {
                    throw new Error('Profile fetch failed');
                }

                const data = await response.json();
                setUserId(data.userId || data.user_id || '');
                setCreatedAt(data.createdAt || data.created_at || '');
                setProfileName(data.nickname || data.name || '');
                setPhoneNumber(data.phoneNumber || data.phone_number || '');
                setRole(data.role || '');
            } catch (error) {
                toast.error('프로필 정보를 불러오지 못했습니다.');
            }
        };

        fetchProfile();
    }, []);

    const handleSaveProfile = async () => {
        try {
            const headers = getAuthHeaders();
            if (!headers) {
                handleUnauthorized();
                return;
            }
            headers['Content-Type'] = 'application/json';

            const response = await fetch(buildApiUrl('/users/me'), {
                method: 'PATCH',
                headers,
                body: JSON.stringify({
                    nickname: profileName,
                }),
            });

            if (response.status === 401) {
                handleUnauthorized();
                return;
            }

            if (!response.ok) {
                throw new Error('Profile update failed');
            }

            const data = await response.json();
            setProfileName(data.nickname || data.name || profileName);
            setPhoneNumber(data.phoneNumber || data.phone_number || phoneNumber);
            setRole(data.role || role);
            setCreatedAt(data.createdAt || data.created_at || createdAt);
            setUserId(data.userId || data.user_id || userId);
            setIsEditing(false);
            toast.success('프로필이 업데이트되었습니다.');
        } catch (error) {
            toast.error('프로필 업데이트에 실패했습니다.');
        }
    };

    const handleDeleteAccount = async () => {
        const confirmed = window.confirm('정말 탈퇴하시겠습니까?');
        if (!confirmed) {
            return;
        }

        try {
            const headers = getAuthHeaders();
            if (!headers) {
                handleUnauthorized();
                return;
            }

            const response = await fetch(buildApiUrl('/users/me'), {
                method: 'DELETE',
                headers,
            });

            if (response.status === 401) {
                handleUnauthorized();
                return;
            }

            if (!response.ok) {
                throw new Error('Delete failed');
            }

            clearAuth();
            toast.success('회원 탈퇴가 완료되었습니다.');
            navigate(paths.login, { replace: true });
        } catch (error) {
            toast.error('회원 탈퇴에 실패했습니다.');
        }
    };

    return (
        <Card>
            <div className="flex items-center justify-between mb-6">
                <h2 className="text-2xl font-bold">프로필 관리</h2>
                {!isEditing ? (
                    <Button variant="outline" size="sm" onClick={() => setIsEditing(true)}>
                        <Edit2 className="w-4 h-4" />
                        편집
                    </Button>
                ) : (
                    <Button size="sm" onClick={handleSaveProfile}>
                        <Check className="w-4 h-4" />
                        저장
                    </Button>
                )}
            </div>

            <div className="space-y-6">
                {/* Avatar */}
                <div className="flex items-center gap-4">
                    <div className="w-20 h-20 rounded-full bg-gradient-to-br from-primary to-[#9BB9FF] flex items-center justify-center text-white text-2xl font-bold">
                        {profileName ? profileName[0] : '?'}
                    </div>
                    {/* {isEditing && (
            <Button variant="outline" size="sm">
              사진 변경
            </Button>
          )} */}
                </div>

                {/* Form */}
                <div className="space-y-4">
                    <div>
                        <Input
                            label="닉네임"
                            value={profileName}
                            onChange={(e) => setProfileName(e.target.value)}
                            disabled={!isEditing}
                        />
                    </div>
                </div>

                <div className="pt-4 border-t border-border">
                    <div className="flex items-center justify-between">
                        <span className="text-sm text-muted-foreground">회원 탈퇴</span>
                        <Button variant="outline" size="sm" className="text-destructive" onClick={handleDeleteAccount}>
                            탈퇴하기
                        </Button>
                    </div>
                </div>

                {/* Social Connections */}
                <div className="pt-4 border-t border-border">
                    <h3 className="font-medium mb-4">소셜 계정 연결</h3>
                    <div className="space-y-3">
                        <div className="flex items-center justify-between p-3 bg-secondary rounded-lg">
                            <div className="flex items-center gap-3">
                                <div className="w-8 h-8 bg-white rounded-full flex items-center justify-center">
                                    <svg className="w-5 h-5" viewBox="0 0 24 24">
                                        <path
                                            fill="currentColor"
                                            d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
                                        />
                                        <path
                                            fill="currentColor"
                                            d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
                                        />
                                    </svg>
                                </div>
                                <span>Google</span>
                            </div>
                            <span className="text-sm text-green-600 font-medium">Connected</span>
                        </div>

                        <div className="flex items-center justify-between p-3 bg-secondary rounded-lg">
                            <div className="flex items-center gap-3">
                                <div className="w-8 h-8 bg-black rounded-full flex items-center justify-center">
                                    <svg className="w-5 h-5 text-white" viewBox="0 0 24 24" fill="currentColor">
                                        <path d="M12 3c-5.523 0-10 3.48-10 7.791 0 2.79 1.884 5.234 4.666 6.522l-1.192 4.364c-.045.166.045.34.209.405.061.024.128.027.191.008l5.18-1.585c.311.03.626.046.946.046 5.523 0 10-3.48 10-7.791S17.523 3 12 3z" />
                                    </svg>
                                </div>
                                <span>kakao</span>
                            </div>
                            <Button variant="outline" size="sm">
                                Connect
                            </Button>
                        </div>
                    </div>
                </div>
            </div>
        </Card>
    );
}
