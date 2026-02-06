import { useState } from 'react';
import { Card } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';

export function NotificationSettings() {
    const [emailNotifications, setEmailNotifications] = useState(true);
    const [kakaoNotifications, setKakaoNotifications] = useState(false);

    return (
        <Card>
            <h2 className="text-2xl font-bold mb-6">알림 설정</h2>

            <div className="space-y-6">
                <div className="flex items-center justify-between p-4 bg-secondary rounded-xl">
                    <div className="flex-1">
                        <p className="font-medium mb-1">이메일 알림</p>
                        <p className="text-sm text-muted-foreground">
                            예매 확인, 공연 안내 등의 알림을 이메일로 받습니다(준비 중)
                        </p>
                    </div>
                    <label className="relative inline-flex items-center cursor-pointer">
                        <input
                            type="checkbox"
                            checked={emailNotifications}
                            onChange={(e) => setEmailNotifications(e.target.checked)}
                            className="sr-only peer"
                        />
                        <div className="w-11 h-6 bg-muted rounded-full peer peer-checked:bg-primary transition-colors">
                            <div
                                className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full transition-transform ${emailNotifications ? 'translate-x-5' : ''
                                    }`}
                            />
                        </div>
                    </label>
                </div>

                <div className="flex items-center justify-between p-4 bg-secondary rounded-xl">
                    <div className="flex-1">
                        <p className="font-medium mb-1">카카오톡 알림</p>
                        <p className="text-sm text-muted-foreground">
                            중요한 공지사항을 카카오톡으로 받습니다 (준비 중)
                        </p>
                    </div>
                    <label className="relative inline-flex items-center cursor-pointer">
                        <input
                            type="checkbox"
                            checked={kakaoNotifications}
                            onChange={(e) => setKakaoNotifications(e.target.checked)}
                            disabled
                            className="sr-only peer"
                        />
                        <div className="w-11 h-6 bg-muted rounded-full peer peer-checked:bg-primary transition-colors opacity-50">
                            <div
                                className={`absolute top-0.5 left-0.5 w-5 h-5 bg-white rounded-full transition-transform ${kakaoNotifications ? 'translate-x-5' : ''
                                    }`}
                            />
                        </div>
                    </label>
                </div>

                <div className="pt-4 border-t border-border">
                    <h3 className="font-medium mb-4">알림 카테고리</h3>
                    <div className="space-y-3">
                        {[
                            '예매 확인 및 티켓 발송',
                            '공연 일정 변경 안내',
                            '교환 요청 알림',
                            '프로모션 및 이벤트',
                        ].map((category) => (
                            <label key={category} className="flex items-center gap-3 cursor-pointer">
                                <input
                                    type="checkbox"
                                    defaultChecked
                                    className="w-4 h-4 rounded border-border accent-primary"
                                />
                                <span className="text-sm">{category}</span>
                            </label>
                        ))}
                    </div>
                </div>
            </div>
        </Card>
    );
}
