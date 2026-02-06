import { useState } from 'react';
import { Button } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { useNavigate } from 'react-router-dom';
import { paths } from '@/app/router/paths';
import { createDummyUsers, loginGuest } from '@/domains/auth/api/auth.api';
import { setAuth } from '@/shared/storage/authStorage';

export function GuestLoginPage() {
    const navigate = useNavigate();
    const [dummyUsers, setDummyUsers] = useState([]);
    const [loginUserId, setLoginUserId] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');

    const handleCreateDummyUsers = async () => {
        try {
            setLoading(true);
            setError('');
            const userIds = await createDummyUsers();
            setDummyUsers(userIds);
        } catch (err) {
            setError('더미 유저 생성에 실패했습니다.');
            console.error(err);
        } finally {
            setLoading(false);
        }
    };

    const handleGuestLogin = async () => {
        if (!loginUserId) {
            setError('User ID를 입력해주세요.');
            return;
        }

        try {
            setLoading(true);
            setError('');
            const response = await loginGuest(loginUserId);

            console.log(response);

            const { accessToken, refreshToken, user } = response;
            setAuth({
                accessToken,
                refreshToken,
                user: user
            });

            navigate(paths.home);
        } catch (err) {
            setError('로그인에 실패했습니다. 올바른 User ID인지 확인해주세요.');
            console.error(err);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="min-h-screen bg-background flex items-center justify-center px-6">
            <div className="w-full max-w-md">
                <div className="text-center mb-8">
                    <button
                        onClick={() => navigate(paths.login)}
                        className="text-muted-foreground hover:text-foreground mb-4 transition-colors"
                    >
                        ← 뒤로가기
                    </button>
                    <h1 className="text-3xl font-bold mb-2">게스트 로그인</h1>
                    <p className="text-muted-foreground">테스트를 위한 임시 계정으로 접속합니다</p>
                </div>

                <Card className="p-8 space-y-8">
                    {/* Section 1: Create Dummy Users */}
                    {/* <div className="space-y-4">
                        <h2 className="text-lg font-semibold">1. 더미 유저 생성</h2>
                        <Button
                            onClick={handleCreateDummyUsers}
                            disabled={loading}
                            className="w-full"
                            variant="outline"
                        >
                            게스트 회원가입 (10명 생성)
                        </Button>

                        {dummyUsers.length > 0 && (
                            <div className="bg-slate-950 text-slate-50 p-4 rounded-md font-mono text-sm overflow-x-auto">
                                <p className="opacity-70 mb-2">Generated User IDs:</p>
                                <div>[{dummyUsers.join(', ')}]</div>
                            </div>
                        )}
                    </div> */}

                    {/* <div className="h-px bg-border" /> */}

                    {/* Section 2: Guest Login */}
                    <div className="space-y-4">
                        {/* <h2 className="text-lg font-semibold">2. 게스트 로그인</h2> */}
                        <div className="flex gap-2">
                            <input
                                type="number"
                                placeholder="User ID 입력"
                                value={loginUserId}
                                onChange={(e) => setLoginUserId(e.target.value)}
                                className="flex-1 h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background file:border-0 file:bg-transparent file:text-sm file:font-medium placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
                            />
                            <Button
                                onClick={handleGuestLogin}
                                disabled={loading || !loginUserId}
                            >
                                로그인
                            </Button>
                        </div>
                    </div>

                    {error && (
                        <p className="text-sm text-destructive text-center">{error}</p>
                    )}
                </Card>
            </div>
        </div>
    );
}
